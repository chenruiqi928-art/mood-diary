import request from '../utils/request'

// 新增快速心情记录或完整日记
export function createDiary(data) {
  return request.post('/diaries', data)
}

// 分页查询当前用户的日记
export function getDiaryPage(params = {}) {
  return request.get('/diaries', {
    params
  })
}

// 根据日记ID查询完整日记详情
export function getDiaryDetail(id) {
  return request.get(`/diaries/${id}`)
}

// 修改指定日记
export function updateDiary(id, data) {
  return request.put(`/diaries/${id}`, data)
}

// 删除指定日记
export function deleteDiary(id) {
  return request.delete(`/diaries/${id}`)
}

// 生成或重新生成AI情绪分析
export function analyzeDiary(id) {
  return request.post(`/diaries/${id}/analysis`, null, {
    timeout: 45000
  })
}

// 查询已有的AI分析结果
export function getDiaryAnalysis(id) {
  return request.get(`/diaries/${id}/analysis`)
}

// 收藏或取消收藏日记
export function updateDiaryFavorite(id, favorite) {
  return request.put(`/diaries/${id}/favorite`, null, {
    params: {
      favorite
    }
  })
}
