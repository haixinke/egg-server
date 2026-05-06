import { post } from '../../utils/request'

Page({
  data: {
    petName: '',
    birthDate: '',
    birthTime: '',
    submitting: false,
  },

  onLoad() {
    const today = new Date()
    this.setData({
      birthDate: this.formatDate(today),
      birthTime: this.formatTime(today),
    })
  },

  onNameInput(e) {
    this.setData({ petName: e.detail.value })
  },

  onDateChange(e) {
    this.setData({ birthDate: e.detail.value })
  },

  onTimeChange(e) {
    this.setData({ birthTime: e.detail.value })
  },

  async onSubmit() {
    const { petName, birthDate, birthTime, submitting } = this.data
    if (submitting) return
    if (!petName.trim()) {
      wx.showToast({ title: '请给伙伴起个名字', icon: 'none' })
      return
    }
    if (!birthDate || !birthTime) {
      wx.showToast({ title: '请选择出生时刻', icon: 'none' })
      return
    }

    this.setData({ submitting: true })

    try {
      const birthDatetime = `${birthDate}T${birthTime}:00`
      const res = await post('/ai-pets', {
        name: petName.trim(),
        birthDatetime,
        autoCalculateEightChar: true,
      })

      if (res.code === 200 && res.data) {
        wx.setStorageSync('ai_pet_id', res.data.id)
        wx.showToast({ title: '创建成功！', icon: 'success' })
        setTimeout(() => {
          wx.switchTab({ url: '/pages/chat/chat' })
        }, 500)
      } else {
        wx.showToast({ title: res.message || '创建失败', icon: 'none' })
      }
    } catch {
      wx.showToast({ title: '网络异常，请重试', icon: 'none' })
    } finally {
      this.setData({ submitting: false })
    }
  },

  formatDate(date) {
    const y = date.getFullYear()
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const d = String(date.getDate()).padStart(2, '0')
    return `${y}-${m}-${d}`
  },

  formatTime(date) {
    const h = String(date.getHours()).padStart(2, '0')
    const m = String(date.getMinutes()).padStart(2, '0')
    return `${h}:${m}`
  },
})
