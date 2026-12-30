import request from '../utils/request'

// 用户注册
export function register(data) {
  return request.post('/auth/register', data)
}

// 用户登录
export function login(data) {
  return request.post('/auth/login', data)
}

// 用户退出登录
export function logout(token) {
  return request.post('/auth/logout', null, {
    headers: {
      Authorization: `Bearer ${token}`
    }
  })
}
