import { get, post, put } from '../../utils/request'
import { getAiPetId } from '../../utils/auth'
import { EMOTION_COLORS, EMOTION_LABELS, ELEMENT_LABELS } from '../../constants/index'

Page({
  _messageLoading: false,

  data: {
    statusBarHeight: 44,
    conversations: [],
    currentConversation: null,
    messages: [],
    touchStartX: 0,
    touchStartY: 0,
    inputText: '',
    sending: false,

    petInfo: null,
    panelCollapsed: false,
    isEditing: false,
    editName: '',
    editBirthDate: '',
    editBirthTime: '',

    currentEmotionType: '',
    currentEmotionLabel: '',
    currentEmotionColor: '#B39DDB',
    currentEmotionScore: 0,

    showDrawer: false,

    messagePage: 1,
    messageHasMore: true,
    conversationPage: 1,
    conversationHasMore: true,

    showPromptModal: false,
    promptContent: '',
    promptLoading: false,
  },

  onLoad() {
    const sysInfo = wx.getSystemInfoSync()
    this.setData({ statusBarHeight: sysInfo.statusBarHeight || 44 })
  },

  async onShow() {
    const app = getApp()

    // 先等待首次登录完成
    if (app.loginReady) {
      await app.loginReady
    }

    // 验证 token 是否仍有效（处理长时间未退出导致 token 过期的情况）
    try {
      const tokenValid = await app.verifyToken()
      if (!tokenValid) {
        // token 已过期，强制重新登录
        await app.forceRelogin()
      }
    } catch {
      wx.showToast({ title: '登录失败，请下拉刷新', icon: 'none' })
    }

    this.loadPetInfo()
    this.loadConversations(true)
  },

  async loadPetInfo() {
    const aiPetId = getAiPetId()
    if (!aiPetId) return

    try {
      // 用 /mine 接口获取完整宠物信息（含 name）
      const [infoRes, personalityRes] = await Promise.all([
        get('/ai-pets/mine'),
        get(`/ai-pets/${aiPetId}/personality`),
      ])

      const infoData = infoRes.code === 200 && infoRes.data ? infoRes.data : {}
      const personalityData = personalityRes.code === 200 && personalityRes.data ? personalityRes.data : {}

      const petInfo = {
        name: infoData.name || '笨笨',
        zodiacSignName: infoData.zodiacSignName || '',
        birthDatetime: infoData.birthDatetime || '',
        ...personalityData,
        mainElementLabel: ELEMENT_LABELS[personalityData.mainElement] || personalityData.mainElement || '',
      }

      this.setData({ petInfo })
    } catch {
      // 加载失败静默处理
    }
  },

  async loadConversations(refresh = false) {
    if (refresh) {
      this.setData({ conversationPage: 1, conversationHasMore: true })
    }

    const { conversationPage, conversations } = this.data
    try {
      const res = await get('/conversations', {
        page: conversationPage,
        size: 20,
      })

      if (res.code === 200 && res.data) {
        const list = res.data
        const items = list.records || list || []
        this.setData({
          conversations: refresh ? items : [...conversations, ...items],
          conversationHasMore: items.length >= 20,
          conversationPage: conversationPage + 1,
        })
        // 如果没有选中对话，弹出抽屉让用户选择
        if (refresh && items.length > 0 && !this.data.currentConversation) {
          this.setData({ showDrawer: true })
        }
      }
    } catch {
      // 加载失败静默处理
    }
  },

  toggleDrawer() {
    this.setData({ showDrawer: !this.data.showDrawer })
  },

  async onSelectConversation(e) {
    const id = e.currentTarget.dataset.id
    const conv = this.data.conversations.find(c => c.id === id)
    if (conv) {
      this.setData({
        currentConversation: conv,
        showDrawer: false,
        messages: [],
        messagePage: 1,
        messageHasMore: true,
      })
      await this.loadMessages(true)
    }
  },

  async onCreateConversation() {
    const aiPetId = getAiPetId()
    if (!aiPetId) return

    try {
      const res = await post('/conversations', { aiPetId })
      if (res.code === 200 && res.data) {
        this.setData({
          currentConversation: res.data,
          showDrawer: false,
          messages: [],
          messagePage: 1,
          messageHasMore: true,
        })
        this.loadConversations(true)
      }
    } catch {
      // 创建失败静默处理
    }
  },

  async loadMessages(refresh = false) {
    if (this._messageLoading) return
    const { currentConversation, messagePage, messages } = this.data
    if (!currentConversation) return

    if (refresh) {
      this.setData({ messagePage: 1, messageHasMore: true })
    }

    this._messageLoading = true
    try {
      const res = await get(
        `/conversations/${currentConversation.id}/messages`,
        { page: this.data.messagePage, size: 20 }
      )

      if (res.code === 200 && res.data) {
        const list = res.data
        const items = list.records || list || []
        const sorted = [...items].sort((a, b) =>
          new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
        )
        this.setData({
          messages: refresh ? sorted : [...sorted, ...messages],
          messageHasMore: items.length >= 20,
          messagePage: this.data.messagePage + 1,
        })
        this.scrollToBottom()
        this.updateEmotionFromMessages(sorted)
      }
    } catch {
      // 加载失败静默处理
    } finally {
      this._messageLoading = false
    }
  },

  updateEmotionFromMessages(msgs) {
    for (let i = msgs.length - 1; i >= 0; i--) {
      const msg = msgs[i]
      if (msg.emotionType && msg.role === 1) {
        const emotionType = msg.emotionType
        const score = Math.abs(msg.emotionScore || 0)
        const percentage = Math.round(score * 100)
        this.setData({
          currentEmotionType: emotionType,
          currentEmotionLabel: EMOTION_LABELS[emotionType] || emotionType,
          currentEmotionColor: EMOTION_COLORS[emotionType] || '#6C9BFF',
          currentEmotionScore: percentage,
        })
        return
      }
    }
  },

  onInput(e) {
    this.setData({ inputText: e.detail.value })
  },

  async onSend() {
    const { inputText, currentConversation, sending, messages } = this.data
    if (sending || !inputText.trim() || !currentConversation) return

    this.setData({ sending: true, inputText: '' })

    const userMessage = {
      id: 0,
      conversationId: currentConversation.id,
      role: 1,
      content: inputText.trim(),
      emotionScore: null,
      emotionType: null,
      createdAt: new Date().toISOString(),
    }
    this.setData({ messages: [...messages, userMessage] })
    this.scrollToBottom()

    try {
      const messageId = `msg_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`
      const res = await post(
        `/conversations/${currentConversation.id}/messages`,
        { content: inputText.trim(), messageId }
      )

      if (res.code === 200 && res.data) {
        const aiMessage = {
          id: res.data.aiMessageId,
          conversationId: currentConversation.id,
          role: 2,
          content: res.data.aiContent,
          emotionScore: null,
          emotionType: null,
          createdAt: res.data.createdAt,
        }
        this.setData({ messages: [...this.data.messages, aiMessage] })
        this.scrollToBottom()
        this.loadPetInfo()
        this.loadMessages(true)
      } else {
        wx.showToast({ title: res.message || '发送失败', icon: 'none' })
      }
    } catch {
      wx.showToast({ title: '网络异常，请重试', icon: 'none' })
    } finally {
      this.setData({ sending: false })
    }
  },

  togglePanel() {
    this.setData({ panelCollapsed: !this.data.panelCollapsed })
  },

  startEdit() {
    const { petInfo } = this.data
    const birthDatetime = petInfo.birthDatetime || ''
    let birthDate = ''
    let birthTime = ''
    if (birthDatetime) {
      const match = birthDatetime.match(/(\d{4}-\d{2}-\d{2})[T\s](\d{2}:\d{2})/)
      if (match) {
        birthDate = match[1]
        birthTime = match[2]
      }
    }
    this.setData({
      isEditing: true,
      editName: petInfo.name || '',
      editBirthDate: birthDate,
      editBirthTime: birthTime,
    })
  },

  cancelEdit() {
    this.setData({ isEditing: false })
  },

  onNameInput(e) {
    this.setData({ editName: e.detail.value })
  },

  onBirthDateChange(e) {
    this.setData({ editBirthDate: e.detail.value })
  },

  onBirthTimeChange(e) {
    this.setData({ editBirthTime: e.detail.value })
  },

  async savePetInfo() {
    const { editName, editBirthDate, editBirthTime } = this.data
    const name = editName.trim()
    if (!name) {
      wx.showToast({ title: '请输入名称', icon: 'none' })
      return
    }

    const aiPetId = getAiPetId()
    if (!aiPetId) return

    // 构建更新数据
    const updateData = { name }
    if (editBirthDate) {
      updateData.birthDatetime = editBirthTime
        ? `${editBirthDate}T${editBirthTime}:00`
        : `${editBirthDate}T00:00:00`
    }

    try {
      wx.showLoading({ title: '保存中...', mask: true })
      const res = await put(`/ai-pets/${aiPetId}`, updateData)
      wx.hideLoading()

      if (res.code === 200) {
        wx.showToast({ title: '保存成功', icon: 'success' })
        this.setData({ isEditing: false })
        await this.loadPetInfo()
      } else {
        wx.showToast({ title: res.message || '保存失败', icon: 'none' })
      }
    } catch {
      wx.hideLoading()
      wx.showToast({ title: '网络异常，请重试', icon: 'none' })
    }
  },

  onTouchStart(e) {
    this.setData({
      touchStartX: e.touches[0].clientX,
      touchStartY: e.touches[0].clientY,
    })
  },

  onTouchMove(e) {},

  onTouchEnd(e) {
    const { touchStartX, touchStartY, showDrawer } = this.data
    const endX = e.changedTouches[0].clientX
    const endY = e.changedTouches[0].clientY
    const dx = endX - touchStartX
    const dy = Math.abs(endY - touchStartY)

    // 左边缘右滑打开，右滑关闭
    if (dy < 50) { // 纵向偏移小，算横向滑动
      if (!showDrawer && touchStartX < 60 && dx > 80) {
        this.setData({ showDrawer: true })
      } else if (showDrawer && dx < -80) {
        this.setData({ showDrawer: false })
      }
    }
  },

  onDrawerMaskTap() {
    this.setData({ showDrawer: false })
  },

  scrollToBottom() {
    wx.pageScrollTo({ scrollTop: 99999, duration: 300 })
  },

  onPullDownRefresh() {
    Promise.all([
      this.loadPetInfo(),
      this.loadMessages(true),
    ]).then(() => wx.stopPullDownRefresh())
  },

  onPageScroll(e) {
    // 滚动到顶部时加载更早的历史消息
    if (e.scrollTop < 100 && !this._messageLoading && this.data.messageHasMore && this.data.currentConversation) {
      this._prevScrollTop = e.scrollTop
      this.loadHistory()
    }
    this._prevScrollTop = e.scrollTop
  },

  async loadHistory() {
    if (this._messageLoading) return
    const { currentConversation } = this.data
    if (!currentConversation) return

    this._messageLoading = true
    try {
      const res = await get(
        `/conversations/${currentConversation.id}/messages`,
        { page: this.data.messagePage, size: 20 }
      )

      if (res.code === 200 && res.data) {
        const list = res.data
        const items = list.records || list || []
        if (items.length === 0) {
          this.setData({ messageHasMore: false })
          return
        }

        const sorted = [...items].sort((a, b) =>
          new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
        )
        const prevMessages = this.data.messages
        const merged = [...sorted, ...prevMessages]

        this.setData({
          messages: merged,
          messageHasMore: items.length >= 20,
          messagePage: this.data.messagePage + 1,
        })

        // 滚动到加载前看到的消息位置，保持阅读位置不跳动
        const offset = prevMessages.length > 0
          ? sorted.length * 80  // 估算历史消息的高度
          : 0
        wx.pageScrollTo({ scrollTop: offset, duration: 0 })
      }
    } catch {
      // 加载失败静默处理
    } finally {
      this._messageLoading = false
    }
  },

  async onShowPrompt(e) {
    const { messageId } = e.detail
    const { currentConversation } = this.data

    if (!currentConversation || !messageId) return

    this.setData({ showPromptModal: true, promptContent: '加载中...', promptLoading: true })

    try {
      const res = await get(`/conversations/${currentConversation.id}/messages/${messageId}/prompt`)

      if (res.code === 200 && res.data) {
        const chatPrompt = res.data.chatPrompt || '暂无提示词内容'
        this.setData({ promptContent: chatPrompt, promptLoading: false })
      } else {
        const msg = res.message || '获取提示词失败'
        this.setData({ promptContent: `获取失败：${msg}`, promptLoading: false })
      }
    } catch (err) {
      this.setData({ promptContent: '获取提示词失败，请稍后重试', promptLoading: false })
    }
  },

  onClosePromptModal() {
    this.setData({ showPromptModal: false, promptContent: '' })
  },
})
