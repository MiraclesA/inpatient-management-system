import { spawn, spawnSync } from 'node:child_process'
import { existsSync, readdirSync } from 'node:fs'
import net from 'node:net'
import path from 'node:path'

// Do not rebuild a JAR that another running instance may have open on Windows.
async function portInUse(port) {
  return new Promise((resolve) => {
    const socket = net.createConnection({ host: '127.0.0.1', port })
    socket.setTimeout(1000)
    socket.once('connect', () => { socket.destroy(); resolve(true) })
    socket.once('error', () => resolve(false))
    socket.once('timeout', () => { socket.destroy(); resolve(false) })
  })
}

const busyPorts = []
for (const port of [8080, 5173]) {
  if (await portInUse(port)) busyPorts.push(port)
}
if (busyPorts.length) {
  console.error(`端口 ${busyPorts.join('、')} 已被占用。如果系统已打开，请直接使用现有页面。`)
  process.exit(1)
}

// Prefer a configured JDK; this computer also has a JDK bundled with Android Studio.
const homes = [process.env.JAVA_HOME, 'D:/Android Studio/Anroid Studio/jbr', '']
  .filter((value, index, all) => value !== undefined && all.indexOf(value) === index)
const javaPath = (home) => home ? path.join(home, 'bin', 'java.exe') : 'java'
const javaHome = homes.find((home) => spawnSync(javaPath(home), ['-version'], { stdio: 'ignore' }).status === 0)
if (javaHome === undefined) {
  console.error('找不到可用的 Java，请安装 JDK 17 或更高版本并设置 JAVA_HOME。')
  process.exit(1)
}

const wrapperRoot = path.join(process.env.USERPROFILE || '', '.m2', 'wrapper', 'dists', 'apache-maven-3.9.16')
const cachedMaven = existsSync(wrapperRoot)
  ? readdirSync(wrapperRoot).map((entry) => path.join(wrapperRoot, entry, 'bin', 'mvn.cmd')).find(existsSync)
  : undefined
const maven = cachedMaven || 'mvn.cmd'
const build = spawnSync(`"${maven}" -f backend/pom.xml package -DskipTests`, {
  shell: true,
  stdio: 'inherit',
  env: { ...process.env, JAVA_HOME: javaHome || process.env.JAVA_HOME },
})
if (build.status !== 0) {
  console.error('后端构建失败，请检查 Maven、Java 和依赖下载。')
  process.exit(build.status || 1)
}

const children = [
  spawn(javaPath(javaHome), ['-jar', 'backend/target/inpatient-backend-1.0.0.jar'], { stdio: 'inherit' }),
  spawn(process.execPath, ['node_modules/vite/bin/vite.js', '--host', '127.0.0.1'], { stdio: 'inherit' }),
]
let stopping = false
function stop() {
  if (stopping) return
  stopping = true
  for (const child of children) child.kill()
}
process.on('SIGINT', stop)
process.on('SIGTERM', stop)
for (const child of children) {
  child.on('error', (error) => { console.error(error.message); process.exitCode = 1; stop() })
  child.on('exit', (code) => { if (!stopping && code !== 0) { process.exitCode = code || 1; stop() } })
}
