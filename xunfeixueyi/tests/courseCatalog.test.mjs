import test from 'node:test'
import assert from 'node:assert/strict'

import { filterCourseCatalog, normalizeCourseList } from '../src/utils/courseCatalog.js'

const courses = [
  {
    id: 1,
    title: '英语阅读主旨判断',
    category: '英语',
    tags: ['英语', '8-12岁']
  },
  {
    id: 2,
    title: '英语阅读表达提升',
    category: '英语',
    tags: ['英语', '阅读理解']
  },
  {
    id: 3,
    title: '数学函数思维补强',
    category: '数学',
    tags: ['数学', '思维逻辑']
  }
]

test('filterCourseCatalog filters by category tab and keyword together', () => {
  const result = filterCourseCatalog(courses, {
    category: '数学',
    keyword: '思维'
  })

  assert.deepEqual(result.map((course) => course.id), [3])
})

test('filterCourseCatalog treats 全部课程 as an unselected category', () => {
  const result = filterCourseCatalog(courses, {
    category: '全部课程',
    keyword: ''
  })

  assert.deepEqual(result.map((course) => course.id), [1, 2, 3])
})

test('normalizeCourseList accepts list, records and plain array responses', () => {
  assert.deepEqual(normalizeCourseList({ list: courses }).map((course) => course.id), [1, 2, 3])
  assert.deepEqual(normalizeCourseList({ records: courses.slice(0, 1) }).map((course) => course.id), [1])
  assert.deepEqual(normalizeCourseList(courses.slice(1)).map((course) => course.id), [2, 3])
})
