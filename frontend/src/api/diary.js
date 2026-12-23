import request from '../utils/request'

// 新增快速心情记录或完整日记
export function createDiary(data) {
  return request.post('/diaries', data)
}