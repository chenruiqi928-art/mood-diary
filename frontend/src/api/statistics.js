import request from '../utils/request'

// 查询指定月份的心情日历
export function getCalendar(month) {
  return request.get('/statistics/calendar', {
    params: {
      month
    }
  })
}

// 查询首页统计概览
export function getOverview() {
  return request.get('/statistics/overview')
}

// 查询最近7天或30天的情绪趋势
export function getTrend(days = 7) {
  return request.get('/statistics/trend', {
    params: {
      days
    }
  })
}