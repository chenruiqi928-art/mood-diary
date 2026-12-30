import request from '../utils/request'

// 查询当前用户个人资料
export function getProfile() {
  return request.get('/user/profile')
}

// 修改当前用户昵称
export function updateNickname(nickname) {
  return request.put('/user/profile', {
    nickname
  })
}

// 修改当前用户密码
export function updatePassword(oldPassword, newPassword) {
  return request.put('/user/password', {
    oldPassword,
    newPassword
  })
}
