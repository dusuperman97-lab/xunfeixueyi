import test from 'node:test'
import assert from 'node:assert/strict'

import { filterQuestions } from '../src/utils/questionFilters.js'

const questions = [
  {
    id: 1,
    courseId: 1,
    type: '单选题',
    knowledgePoint: '左右极限',
    title: '极限是否存在'
  },
  {
    id: 2,
    courseId: 2,
    type: '判断题',
    knowledgePoint: '图像判断',
    title: '函数图像断开'
  }
]

test('filterQuestions filters by course, knowledge point, type and keyword together', () => {
  const result = filterQuestions(questions, {
    courseId: 1,
    knowledgePoint: '左右极限',
    type: '单选题',
    keyword: '极限'
  })

  assert.deepEqual(result.map((question) => question.id), [1])
})

test('filterQuestions treats 全部 as an unselected filter', () => {
  const result = filterQuestions(questions, {
    courseId: '全部',
    knowledgePoint: '全部',
    type: '全部',
    keyword: ''
  })

  assert.deepEqual(result.map((question) => question.id), [1, 2])
})
