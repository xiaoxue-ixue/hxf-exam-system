import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

export default defineConfig({
  plugins: [uni()],
  server: {
    // 0.0.0.0 让同一局域网内的手机 / MuMu 也能访问 H5
    host: '0.0.0.0',
    port: 5175,
  },
})
