import fs from 'fs'
import path from 'path'

export default function createTimestamp() {
  return {
    name: 'vite-plugin-timestamp',
    apply: 'build',
    async writeBundle(options, bundle) {
      const timestamp = Date.now().toString()
      const outDir = options.dir || 'dist'
      const indexPath = path.join(outDir, 'index.html')
      
      if (!fs.existsSync(indexPath)) {
        return
      }
      
      let content = fs.readFileSync(indexPath, 'utf-8')
      
      content = content.replace(/<script[^>]+src="([^"]+)"[^>]*>/g, (match, src) => {
        if (src.includes('.js')) {
          const separator = src.includes('?') ? '&' : '?'
          return match.replace(src, src + separator + 't=' + timestamp)
        }
        return match
      })
      
      content = content.replace(/<link[^>]+href="([^"]+)"[^>]*>/g, (match, href) => {
        if (href.includes('.css')) {
          const separator = href.includes('?') ? '&' : '?'
          return match.replace(href, href + separator + 't=' + timestamp)
        }
        return match
      })
      
      fs.writeFileSync(indexPath, content, 'utf-8')
      console.log(`[vite-plugin-timestamp] Added timestamp ${timestamp} to index.html resources`)
    }
  }
}