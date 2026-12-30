import request from '../utils/request'

// 获取管理员后台统计数据
export function getDashboard() {
  return request.get('/admin/dashboard')
}

// 分页查询普通用户
export function getUserPage(params) {
  return request.get('/admin/users', {
    params
  })
}

// 修改用户账号状态
export function updateUserStatus(id, status) {
  return request.put(`/admin/users/${id}/status`, {
    status
  })
}
