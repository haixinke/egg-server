Component({
  properties: {
    role: { type: Number, value: 1 },
    content: { type: String, value: '' },
    time: { type: String, value: '' },
    messageId: { type: Number, value: 0 },
  },

  data: {
    isUser: false,
    formattedTime: '',
  },

  observers: {
    'role': function(role) {
      this.setData({ isUser: role === 1 })
    },
    'time': function(time) {
      if (!time) return
      const date = new Date(time)
      const hours = String(date.getHours()).padStart(2, '0')
      const minutes = String(date.getMinutes()).padStart(2, '0')
      this.setData({ formattedTime: `${hours}:${minutes}` })
    },
  },

  methods: {
    onPromptTap() {
      const { messageId, isUser } = this.data
      if (isUser || !messageId) return
      this.triggerEvent('prompttap', { messageId })
    },
  },
})
