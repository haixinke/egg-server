Component({
  properties: {
    visible: { type: Boolean, value: false },
    content: { type: String, value: '' },
  },

  data: {
    formattedContent: '',
  },

  observers: {
    'content': function(content) {
      const formatted = this.formatMarkdown(content)
      this.setData({ formattedContent: formatted })
    },
  },

  methods: {
    onClose() {
      this.triggerEvent('close')
    },

    onCopy() {
      const { content } = this.data
      if (!content) return

      wx.setClipboardData({
        data: content,
        success: () => {
          wx.showToast({ title: '已复制到剪贴板', icon: 'success' })
        },
        fail: () => {
          wx.showToast({ title: '复制失败', icon: 'none' })
        },
      })
    },

    /**
     * 简单的 markdown 转 rich-text nodes 格式
     * 支持的格式：一级/二级/三级标题、粗体、无序列表、有序列表、换行、代码块
     * 注意：rich-text 只支持标准 HTML 标签，不能用 view/text
     */
    formatMarkdown(markdown) {
      if (!markdown) return ''

      let html = markdown

      // 1. 先处理代码块（防止内部内容被转义）
      const codeBlocks = []
      html = html.replace(/```([\s\S]*?)```/g, (match) => {
        codeBlocks.push(match.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'))
        return `\x00CODE${codeBlocks.length - 1}\x00`
      })

      // 2. 转义 HTML 特殊字符（除了已经处理的代码块）
      html = html.replace(/&/g, '&amp;')
                 .replace(/</g, '&lt;')
                 .replace(/>/g, '&gt;')

      // 3. 按行处理，识别行首标记
      const lines = html.split('\n')
      const result = []
      let inList = false
      let listType = '' // 'ul' 或 'ol'
      let listItems = []

      const flushList = () => {
        if (listItems.length > 0) {
          const tagName = listType === 'ol' ? 'ol' : 'ul'
          result.push(`<${tagName} class="markdown-list">${listItems.join('')}</${tagName}>`)
          listItems = []
        }
        inList = false
        listType = ''
      }

      for (let line of lines) {
        const trimmed = line.trim()

        // 一级标题 # text
        if (trimmed.match(/^# [^#]/)) {
          flushList()
          const text = trimmed.substring(2)
          result.push(`<h1 class="markdown-h1">${text}</h1>`)
          continue
        }

        // 二级标题 ## text
        if (trimmed.match(/^## [^#]/)) {
          flushList()
          const text = trimmed.substring(3)
          result.push(`<h2 class="markdown-h2">${text}</h2>`)
          continue
        }

        // 三级标题 ### text
        if (trimmed.match(/^### [^#]/)) {
          flushList()
          const text = trimmed.substring(4)
          result.push(`<h3 class="markdown-h3">${text}</h3>`)
          continue
        }

        // 无序列表项 - text
        const ulMatch = trimmed.match(/^- (.+)$/)
        if (ulMatch) {
          if (inList && listType !== 'ul') flushList()
          inList = true
          listType = 'ul'
          let itemText = ulMatch[1]
          // 处理列表项内的粗体
          itemText = itemText.replace(/\*\*([^*]+)\*\*/g, '<b>$1</b>')
          listItems.push(`<li>${itemText}</li>`)
          continue
        }

        // 有序列表项 数字. text
        const olMatch = trimmed.match(/^(\d+)\. (.+)$/)
        if (olMatch) {
          if (inList && listType !== 'ol') flushList()
          inList = true
          listType = 'ol'
          let itemText = olMatch[2]
          // 处理列表项内的粗体
          itemText = itemText.replace(/\*\*([^*]+)\*\*/g, '<b>$1</b>')
          listItems.push(`<li>${itemText}</li>`)
          continue
        }

        // 空行结束列表
        if (trimmed === '' && inList) {
          flushList()
          continue
        }

        // 普通段落
        if (trimmed !== '') {
          flushList()
          // 处理段落内的粗体
          let paraText = trimmed.replace(/\*\*([^*]+)\*\*/g, '<b>$1</b>')
          result.push(`<p>${paraText}</p>`)
        }
      }

      // 结束前刷新列表
      flushList()

      html = result.join('')

      // 4. 处理行内代码 `code`
      html = html.replace(/`([^`]+)`/g, '<code>$1</code>')

      // 5. 恢复代码块
      html = html.replace(/\x00CODE(\d+)\x00/g, (_, index) => {
        const code = codeBlocks[parseInt(index)].replace(/^```\n?|\n?```$/g, '')
        return `<pre class="markdown-code"><code>${code}</code></pre>`
      })

      return html
    },
  },
})
