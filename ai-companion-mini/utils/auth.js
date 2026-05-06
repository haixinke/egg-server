const STORAGE_KEYS = {
  ACCESS_TOKEN: 'access_token',
  REFRESH_TOKEN: 'refresh_token',
  TOKEN_EXPIRES_AT: 'token_expires_at',
  USER_ID: 'user_id',
  AI_PET_ID: 'ai_pet_id',
}

/** 保存登录信息 */
function setToken(accessToken, refreshToken, expiresIn, userId, aiPetId) {
  const expiresAt = Date.now() + expiresIn * 1000
  wx.setStorageSync(STORAGE_KEYS.ACCESS_TOKEN, accessToken)
  wx.setStorageSync(STORAGE_KEYS.REFRESH_TOKEN, refreshToken)
  wx.setStorageSync(STORAGE_KEYS.TOKEN_EXPIRES_AT, expiresAt)
  wx.setStorageSync(STORAGE_KEYS.USER_ID, userId)
  if (aiPetId) {
    wx.setStorageSync(STORAGE_KEYS.AI_PET_ID, aiPetId)
  }
}

/** 获取 access token */
function getAccessToken() {
  return wx.getStorageSync(STORAGE_KEYS.ACCESS_TOKEN) || ''
}

/** 获取 refresh token */
function getRefreshToken() {
  return wx.getStorageSync(STORAGE_KEYS.REFRESH_TOKEN) || ''
}

/** 获取用户ID */
function getUserId() {
  return wx.getStorageSync(STORAGE_KEYS.USER_ID) || 0
}

/** 获取 AI 宠物 ID */
function getAiPetId() {
  return wx.getStorageSync(STORAGE_KEYS.AI_PET_ID) || 0
}

/** 检查 token 是否过期（提前5分钟判定过期） */
function isTokenExpired() {
  const expiresAt = wx.getStorageSync(STORAGE_KEYS.TOKEN_EXPIRES_AT)
  if (!expiresAt) return true
  return Date.now() >= expiresAt - 5 * 60 * 1000
}

/** 是否已登录（有 token 且未过期） */
function isLoggedIn() {
  return !!getAccessToken() && !isTokenExpired()
}

/** 清除所有认证信息 */
function clearAuth() {
  wx.removeStorageSync(STORAGE_KEYS.ACCESS_TOKEN)
  wx.removeStorageSync(STORAGE_KEYS.REFRESH_TOKEN)
  wx.removeStorageSync(STORAGE_KEYS.TOKEN_EXPIRES_AT)
  wx.removeStorageSync(STORAGE_KEYS.USER_ID)
  wx.removeStorageSync(STORAGE_KEYS.AI_PET_ID)
}

export {
  setToken,
  getAccessToken,
  getRefreshToken,
  getUserId,
  getAiPetId,
  isTokenExpired,
  isLoggedIn,
  clearAuth,
  STORAGE_KEYS,
}
