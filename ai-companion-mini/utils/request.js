import { config } from './config'
import { getAccessToken, getRefreshToken, setToken, clearAuth, isLoggedIn } from './auth'

let isRefreshing = false
let pendingRequests = []
let reloginRetryCount = 0
const MAX_RELOGIN_RETRIES = 2

/** 静默刷新 token */
async function refreshAccessToken() {
  const refreshToken = getRefreshToken()
  if (!refreshToken) return false

  try {
    const res = await new Promise((resolve, reject) => {
      wx.request({
        url: `${config.baseUrl}/auth/refresh`,
        method: 'POST',
        data: { refreshToken },
        header: { 'Content-Type': 'application/json' },
        success: (res) => resolve(res.data),
        fail: reject,
      })
    })

    if (res.code === 200 && res.data) {
      setToken(res.data.accessToken, res.data.refreshToken, res.data.expiresIn, res.data.userId, null)
      return true
    }
    return false
  } catch {
    return false
  }
}

/** 处理等待中的请求队列 */
function processPendingRequests() {
  pendingRequests.forEach(cb => cb())
  pendingRequests = []
}

/** 执行实际请求 */
function doRequest(url, method, data, header) {
  return new Promise((resolve, reject) => {
    const headers = {
      'Content-Type': 'application/json',
      ...header,
    }

    if (isLoggedIn()) {
      headers['Authorization'] = `Bearer ${getAccessToken()}`
    }

    wx.request({
      url: `${config.baseUrl}${url}`,
      method: method,
      data,
      header: headers,
      timeout: 15000,
      success: (res) => {
        resolve(res.data)
      },
      fail: (err) => {
        reject(err)
      },
    })
  })
}

/** 核心请求方法 */
async function request(options) {
  const { url, method = 'GET', data, header = {}, showLoading = false, showError = true } = options

  if (showLoading) {
    wx.showLoading({ title: '加载中...', mask: true })
  }

  try {
    const response = await doRequest(url, method, data, header)

    if (response.code === 200) {
      return response
    }

    // token 过期，尝试刷新
    if (response.code === 4002 && !isRefreshing) {
      isRefreshing = true
      const refreshed = await refreshAccessToken()
      isRefreshing = false

      if (refreshed) {
        processPendingRequests()
        return doRequest(url, method, data, header)
      } else {
        // 刷新失败，限制重试次数
        if (reloginRetryCount >= MAX_RELOGIN_RETRIES) {
          reloginRetryCount = 0
          clearAuth()
          wx.showToast({ title: '登录已过期，请重新进入', icon: 'none' })
          wx.redirectTo({ url: '/pages/create-pet/create-pet' })
          return response
        }

        reloginRetryCount++
        clearAuth()
        const app = getApp()
        if (app && app.forceRelogin) {
          await app.forceRelogin()
          // 重新登录后重试原请求
          return doRequest(url, method, data, header)
        }
        wx.redirectTo({ url: '/pages/create-pet/create-pet' })
        return response
      }
    }

    // token 过期，正在刷新中，排队等待
    if (response.code === 4002 && isRefreshing) {
      return new Promise((resolve) => {
        pendingRequests.push(() => {
          resolve(doRequest(url, method, data, header))
        })
      })
    }

    if (showError) {
      wx.showToast({ title: response.message || '请求失败', icon: 'none', duration: 2000 })
    }

    return response
  } catch (error) {
    if (showError) {
      wx.showToast({ title: '网络连接失败', icon: 'none', duration: 2000 })
    }
    return {
      code: -1,
      message: '网络连接失败',
      data: null,
      timestamp: new Date().toISOString(),
    }
  } finally {
    if (showLoading) {
      wx.hideLoading()
    }
  }
}

/** GET 请求快捷方法 */
function get(url, data, opts) {
  return request({ url, method: 'GET', data, ...opts })
}

/** POST 请求快捷方法 */
function post(url, data, opts) {
  return request({ url, method: 'POST', data, ...opts })
}

/** PUT 请求快捷方法 */
function put(url, data, opts) {
  return request({ url, method: 'PUT', data, ...opts })
}

export { request, get, post, put }
