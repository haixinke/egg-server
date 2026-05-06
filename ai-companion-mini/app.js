import { setToken, isLoggedIn } from './utils/auth'
import { post, get } from './utils/request'

App({
  globalData: {
    userInfo: null,
    petInfo: null,
  },

  onLaunch() {
    // 暴露登录 Promise，页面可通过 await app.loginReady 等待登录完成
    this.loginReady = this.silentLogin()
  },

  /** 静默登录 */
  async silentLogin() {
    // 已登录，验证 token 有效性
    if (isLoggedIn()) {
      const valid = await this.verifyToken()
      if (valid) {
        // token 有效，检查是否有宠物
        const aiPetId = wx.getStorageSync('ai_pet_id')
        if (!aiPetId) {
          wx.redirectTo({ url: '/pages/create-pet/create-pet' })
        }
        return
      }
    }

    // 未登录或 token 无效，执行登录
    await this.doLogin()
  },

  /** 验证当前 token 是否有效 */
  async verifyToken() {
    try {
      const res = await get('/users/me', null, { showError: false })
      return res.code === 200
    } catch {
      return false
    }
  },

  /** 强制重新登录（供页面调用） */
  async forceRelogin() {
    this.loginReady = this.doLogin()
    return this.loginReady
  },

  /** 执行微信静默登录 */
  async doLogin(retryCount = 0) {
    const MAX_RETRIES = 3

    try {
      // 获取微信登录 code
      const loginRes = await new Promise((resolve, reject) => {
        wx.login({ success: resolve, fail: reject })
      })

      // 调用后端登录接口
      const res = await post('/auth/wx-mini-login', {
        code: loginRes.code,
      })

      if (res.code !== 200 || !res.data) {
        wx.showToast({ title: '登录失败，请重试', icon: 'none' })
        throw new Error(res.message || '登录失败')
      }

      const { accessToken, refreshToken, expiresIn, userId, aiPetId, hasAiPet } = res.data
      setToken(accessToken, refreshToken, expiresIn, userId, aiPetId)

      if (!hasAiPet) {
        wx.redirectTo({ url: '/pages/create-pet/create-pet' })
      }
    } catch (err) {
      if (retryCount < MAX_RETRIES) {
        wx.showToast({ title: '网络异常，正在重试', icon: 'none' })
        setTimeout(() => this.doLogin(retryCount + 1), 3000)
      } else {
        wx.showToast({ title: '登录失败，请下拉刷新重试', icon: 'none', duration: 3000 })
      }
    }
  },

  /** 获取宠物信息并缓存到 globalData */
  async loadPetInfo() {
    const aiPetId = wx.getStorageSync('ai_pet_id')
    if (!aiPetId) return null

    try {
      const res = await get(`/ai-pets/${aiPetId}/personality`)
      if (res.code === 200 && res.data) {
        this.globalData.petInfo = res.data
        return res.data
      }
    } catch (err) {
      console.error('获取宠物信息失败:', err)
    }
    return null
  },
})
