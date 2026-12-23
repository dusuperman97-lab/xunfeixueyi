export const tabBarItems = [
  {
    key: 'home',
    text: '首页',
    url: '/pages/home/index',
    icon: 'H'
  },
  {
    key: 'course',
    text: '课程',
    url: '/pages/course/list',
    icon: 'C'
  },
  {
    key: 'path',
    text: '路径',
    url: '/pages/path/index',
    icon: 'P'
  },
  {
    key: 'questionBank',
    text: '题库',
    url: '/pages/question-bank/index',
    icon: 'Q'
  },
  {
    key: 'profile',
    text: '我的',
    url: '/pages/profile/index',
    icon: 'M'
  }
]

export const primaryAction = {
  key: 'assistant',
  text: '问 AI',
  url: '/pages/assistant/index',
  icon: 'AI'
}

export const moduleEntries = [
  {
    key: 'continueLearning',
    text: '继续学习',
    desc: '回到最近小节',
    url: '/pages/course/workspace',
    icon: '学',
    tone: 'green'
  },
  {
    key: 'course',
    text: '课程',
    desc: '查看学习进度',
    url: '/pages/course/list',
    icon: '课',
    tone: 'blue'
  },
  {
    key: 'path',
    text: '路径',
    desc: '按路线补强',
    url: '/pages/path/index',
    icon: '径',
    tone: 'violet'
  },
  {
    key: 'questionBank',
    text: '题库',
    desc: '练习与考试',
    url: '/pages/question-bank/index',
    icon: '题',
    tone: 'orange'
  },
  {
    key: 'assistant',
    text: 'AI 助教',
    desc: '带上下文提问',
    url: '/pages/assistant/index',
    icon: 'AI',
    tone: 'blue'
  },
  {
    key: 'digitalHuman',
    text: '数字人',
    desc: '课程讲解兜底',
    url: '/pages/digital-human/index',
    icon: '人',
    tone: 'coral'
  },
  {
    key: 'profile',
    text: '画像',
    desc: '能力与偏好',
    url: '/pages/profile/index',
    icon: '像',
    tone: 'green'
  },
  {
    key: 'wrongQuestions',
    text: '错题',
    desc: '复盘薄弱点',
    url: '/pages/question-bank/wrong',
    icon: '错',
    tone: 'coral'
  }
]

export function findTabByRoute(route = '') {
  return tabBarItems.find((item) => route.startsWith(item.url)) || tabBarItems[0]
}

export function isTabRoute(url = '') {
  const path = String(url).split('?')[0]
  return tabBarItems.some((item) => item.url === path)
}

export function chooseLoginNavigation(url = '/pages/home/index') {
  return {
    method: isTabRoute(url) ? 'switchTab' : 'redirectTo',
    url
  }
}
