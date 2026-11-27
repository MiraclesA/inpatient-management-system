/* 只能针对配置了隔离后端的 Vite 测试服务执行，会修改演示数据。 */
const { chromium } = require('playwright')
const assert = require('node:assert/strict')

if (process.env.TEST_ISOLATED !== 'yes' || !process.env.TEST_WEB_URL) {
  throw new Error('请设置 TEST_ISOLATED=yes 与指向隔离后端的 TEST_WEB_URL。')
}
const base = new URL(process.env.TEST_WEB_URL)
if (!['127.0.0.1', 'localhost', '::1', '[::1]'].includes(base.hostname) || !base.port || base.port === '5173') {
  throw new Error('测试只能运行在独立本机端口，不能使用常规前端端口。')
}

;(async () => {
  const browser = await chromium.launch({ headless: true, executablePath: process.env.CHROME_PATH || 'C:/Program Files/Google/Chrome/Application/chrome.exe' })
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } })
  const errors = []
  page.on('pageerror', (error) => errors.push(error.message))
  page.setDefaultTimeout(8000)
  const goto = (path) => page.goto(new URL(path, base).toString(), { waitUntil: 'networkidle' })

  // 病人匿名申请出院：公开下拉不展示姓名，提交后出现确认。
  await goto('/request-discharge')
  await page.locator('select option[value="1-1"]').waitFor({ state: 'attached' })
  const publicOptions = await page.locator('select').innerText()
  assert.ok(!publicOptions.includes('陈建国'), '公开床位列表不得显示病人姓名')
  await page.locator('select').selectOption('1-1')
  await page.getByRole('button', { name: '提交出院申请' }).click()
  await page.getByRole('heading', { name: '申请已提交' }).waitFor()

  // 匿名病人呼叫，护士之后应在消息中心看到该条通知。
  await goto('/call')
  await page.locator('select option[value="1-1"]').waitFor({ state: 'attached' })
  await page.locator('select').selectOption('1-1')
  await page.getByRole('button', { name: /呼叫护士/ }).click()
  await page.getByRole('button', { name: /发 起 呼 叫/ }).click()
  await page.locator('.call-success').waitFor()

  // 病人提交住院申请，管理员为其分配空床。
  await goto('/apply')
  await page.getByPlaceholder('请输入真实姓名').fill('界面验收病人')
  await page.getByPlaceholder('如 35').fill('32')
  await page.locator('select').nth(0).selectOption('女')
  await page.getByPlaceholder('请输入手机号').fill('13800009998')
  await page.locator('select').nth(1).selectOption('呼吸内科')
  await page.getByPlaceholder('如 幸福市平安区幸福路12号').fill('详细测试地址')
  await page.getByPlaceholder('请简述症状、患病时长等，便于医生评估').fill('界面测试症状')
  await page.getByRole('button', { name: '提交住院申请' }).click()
  await page.getByText('申请提交成功', { exact: true }).waitFor()
  await goto('/login')

  async function login(role) {
    await page.getByPlaceholder('请输入用户名').fill(role)
    await page.getByPlaceholder('请输入密码').fill('123456')
    await page.getByRole('button', { name: '登 录' }).click()
    await page.waitForURL(/\/patients$/)
    await page.getByRole('heading', { name: '病人总览' }).waitFor()
  }
  async function logout() {
    await page.getByRole('button', { name: '退出' }).click()
    await page.waitForURL(/\/login$/)
  }

  await login('admin')
  await goto('/admission-review')
  const application = page.locator('tr').filter({ hasText: '界面验收病人' })
  await application.getByRole('button', { name: '通过并分配病床' }).click()
  const dialog = page.locator('.modal').filter({ hasText: '通过申请' })
  await dialog.locator('select option[value="1:4"]').waitFor({ state: 'attached' })
  await dialog.locator('select').selectOption('1:4')
  await dialog.getByRole('button', { name: '确认通过' }).click()
  await page.getByText('已通过 界面验收病人 的住院申请并分配病床').waitFor()
  await goto('/wards')
  await page.getByText('界面验收病人', { exact: true }).waitFor()
  await logout()

  // 医生同意未治愈病人出院前须明确确认协商。
  await login('doctor')
  await goto('/discharge')
  const entry = page.locator('.discharge-item').filter({ hasText: '陈建国' })
  await entry.getByRole('button', { name: '审核出院申请' }).click()
  await page.getByText('病人尚未治愈，经协商后同意出院', { exact: true }).locator('..').locator('input').check()
  await page.getByRole('button', { name: '同意出院', exact: true }).click()
  await page.getByText('已同意 陈建国 的出院申请，等待管理员审核').waitFor()
  await logout()

  // 管理员先确认三项模拟费用，再终审并释放床位。
  await login('admin')
  await goto('/discharge')
  const adminEntry = page.locator('.discharge-item').filter({ hasText: '陈建国' })
  await adminEntry.getByRole('button', { name: '条件未满足，不可通过' }).waitFor()
  for (let remaining = 3; remaining > 0; remaining--) {
    await adminEntry.getByRole('button', { name: '缴费', exact: true }).first().click()
    await page.waitForFunction((count) => {
      const entry = [...document.querySelectorAll('.discharge-item')].find((node) => node.textContent.includes('陈建国'))
      return entry && [...entry.querySelectorAll('button')].filter((button) => button.textContent.trim() === '缴费').length === count
    }, remaining - 1)
  }
  await adminEntry.getByRole('button', { name: '终审通过' }).click()
  await page.getByRole('button', { name: '通过，准予出院' }).click()
  await page.getByText('已通过 陈建国 的出院申请，准予出院').waitFor()
  await goto('/wards')
  await page.getByText('陈建国', { exact: true }).waitFor({ state: 'hidden' })
  await logout()

  await login('nurse')
  await goto('/messages')
  await page.getByText('301房1床病人呼叫护士').waitFor()
  assert.deepEqual(errors, [], '页面不应出现未捕获脚本错误')
  console.log('Spring UI 验收通过：匿名出院、呼叫、住院分床、医生审核、模拟费用与终审、护士消息。')
  await browser.close()
})().catch((error) => { console.error(error); process.exit(1) })
