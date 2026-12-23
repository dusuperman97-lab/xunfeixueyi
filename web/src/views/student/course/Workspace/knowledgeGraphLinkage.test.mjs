import test from 'node:test'
import assert from 'node:assert/strict'
import {
  buildKnowledgeGraphLearningContext,
  findSectionPathByNode,
  mergeKnowledgeList,
  normalizeKnowledgePoints,
} from './knowledgeGraphLinkage.js'

const chapters = [
  {
    id: 10,
    chapterName: '第1章 Python基础',
    sectionList: [
      { id: 101, sectionName: '变量与数据类型' },
      { id: 102, sectionName: '流程控制' },
    ],
  },
  {
    id: 20,
    chapterName: '第2章 Web后端',
    sectionList: [
      { id: 201, sectionName: 'REST接口设计' },
    ],
  },
]

const nodes = [
  { uuid: 'course-1', labels: ['Course'], businessId: 1, name: 'Python全栈开发' },
  { uuid: 'chapter-10', labels: ['Chapter'], businessId: 10, name: '第1章 Python基础' },
  { uuid: 'section-101', labels: ['Section'], businessId: 101, name: '变量与数据类型' },
  { uuid: 'section-102', labels: ['Section'], businessId: 102, name: '流程控制' },
  { uuid: 'kp-a', labels: ['KnowledgePoint'], name: '变量命名规范' },
  { uuid: 'kp-b', labels: ['KnowledgePoint'], name: '条件分支' },
]

const edges = [
  { sourceId: 'course-1', targetId: 'chapter-10', type: 'HAS_CHAPTER' },
  { sourceId: 'chapter-10', targetId: 'section-101', type: 'HAS_SECTION' },
  { sourceId: 'chapter-10', targetId: 'section-102', type: 'HAS_SECTION' },
  { sourceId: 'section-101', targetId: 'kp-a', type: 'HAS_KNOWLEDGE_POINT' },
  { sourceId: 'section-102', targetId: 'kp-b', type: 'HAS_KNOWLEDGE_POINT' },
]

test('maps a knowledge point node to its source section and practice scope', () => {
  const context = buildKnowledgeGraphLearningContext(nodes[4], nodes, edges, chapters)

  assert.equal(context.nodeType, 'KnowledgePoint')
  assert.deepEqual(context.knowledgePoints, ['变量命名规范'])
  assert.equal(context.sourceSections.length, 1)
  assert.equal(context.primarySection.section.id, 101)
  assert.equal(context.primarySection.chapter.id, 10)
  assert.equal(context.canOpenLearning, true)
  assert.equal(context.canOpenPractice, true)
})

test('maps a section node to its course content and all linked knowledge points', () => {
  const context = buildKnowledgeGraphLearningContext(nodes[2], nodes, edges, chapters)

  assert.equal(context.nodeType, 'Section')
  assert.equal(context.primarySection.section.id, 101)
  assert.deepEqual(context.knowledgePoints, ['变量命名规范'])
  assert.equal(context.learningTitle, '学习：变量与数据类型')
  assert.equal(context.practiceTitle, '练习：变量与数据类型')
})

test('maps a chapter node to the first section and deduplicated chapter knowledge points', () => {
  const context = buildKnowledgeGraphLearningContext(nodes[1], nodes, edges, chapters)

  assert.equal(context.nodeType, 'Chapter')
  assert.equal(context.primarySection.section.id, 101)
  assert.deepEqual(context.knowledgePoints, ['变量命名规范', '条件分支'])
  assert.equal(context.sourceSections.length, 2)
})

test('maps a course node to all course knowledge points', () => {
  const context = buildKnowledgeGraphLearningContext(nodes[0], nodes, edges, chapters)

  assert.equal(context.nodeType, 'Course')
  assert.deepEqual(context.knowledgePoints, ['变量命名规范', '条件分支'])
  assert.equal(context.sourceSections.length, 3)
})

test('finds a section path from a section graph node business id', () => {
  const path = findSectionPathByNode({ labels: ['Section'], businessId: '201' }, chapters)

  assert.equal(path.section.id, 201)
  assert.equal(path.chapter.id, 20)
})

test('normalizes and merges initial practice knowledge points without duplicates', () => {
  assert.deepEqual(normalizeKnowledgePoints('变量命名规范, 条件分支,变量命名规范'), [
    '变量命名规范',
    '条件分支',
  ])

  assert.deepEqual(
    mergeKnowledgeList(['条件分支', '循环语句'], ['变量命名规范', '条件分支']),
    ['变量命名规范', '条件分支', '循环语句']
  )
})
