import { get } from '../../utils/request'
import { getAiPetId } from '../../utils/auth'

const MEMORY_TYPE_TABS = [
  { key: 'all', label: '全部' },
  { key: 'fact', label: '事实' },
  { key: 'emotion', label: '情感' },
  { key: 'event', label: '事件' },
]

Page({
  data: {
    tabs: MEMORY_TYPE_TABS,
    currentTab: 'all',
    memories: [],
    page: 1,
    hasMore: true,
    loading: false,
    searchKeyword: '',
    isSearchMode: false,
  },

  async onShow() {
    const app = getApp()

    // 先等待首次登录完成
    if (app.loginReady) {
      await app.loginReady
    }

    // 验证 token 是否仍有效（处理长时间未退出导致 token 过期的情况）
    const tokenValid = await app.verifyToken()
    if (!tokenValid) {
      // token 已过期，强制重新登录
      await app.forceRelogin()
    }

    this.loadMemories(true)
  },

  onPullDownRefresh() {
    this.loadMemories(true).then(() => wx.stopPullDownRefresh())
  },

  onTabChange(e) {
    const tab = e.currentTarget.dataset.tab
    this.setData({ currentTab: tab })
    this.loadMemories(true)
  },

  onSearchInput(e) {
    this.setData({ searchKeyword: e.detail.value })
  },

  onSearchConfirm() {
    const keyword = this.data.searchKeyword.trim()
    if (!keyword) {
      this.setData({ isSearchMode: false })
      this.loadMemories(true)
      return
    }
    if (keyword.length > 100) {
      wx.showToast({ title: '搜索内容不能超过100字', icon: 'none' })
      return
    }
    this.searchMemories(keyword)
  },

  onSearchClear() {
    this.setData({ searchKeyword: '', isSearchMode: false })
    this.loadMemories(true)
  },

  async searchMemories(keyword) {
    const aiPetId = getAiPetId()
    if (!aiPetId) return

    this.setData({ loading: true, isSearchMode: true, hasMore: false })

    try {
      const params = { query: keyword }
      if (this.data.currentTab !== 'all') {
        params.type = this.data.currentTab
      }

      const res = await get(`/ai-pets/${aiPetId}/memories/search`, params, { showLoading: true })

      if (res.code === 200 && res.data) {
        const items = res.data || []
        this.setData({ memories: items })
      }
    } catch {
      // 搜索失败静默处理
    } finally {
      this.setData({ loading: false })
    }
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading && !this.data.isSearchMode) {
      this.loadMemories()
    }
  },

  async loadMemories(refresh = false) {
    const { loading } = this.data
    if (loading) return

    if (refresh) {
      this.setData({ page: 1, hasMore: true })
    }

    const aiPetId = getAiPetId()
    if (!aiPetId) return

    this.setData({ loading: true })

    try {
      const params = {
        page: this.data.page,
        size: 10,
      }
      if (this.data.currentTab !== 'all') {
        params.type = this.data.currentTab
      }

      const res = await get(`/ai-pets/${aiPetId}/memories`, params)

      if (res.code === 200 && res.data) {
        const items = res.data.records || []
        const hasMore = res.data.hasMore ?? (items.length >= 10)
        this.setData({
          memories: refresh ? items : [...this.data.memories, ...items],
          hasMore,
          page: this.data.page + 1,
        })
      }
    } catch {
      // 加载失败静默处理
    } finally {
      this.setData({ loading: false })
    }
  },
})
