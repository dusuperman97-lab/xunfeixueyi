import test from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import { dirname, join } from 'node:path'

const workspaceDir = dirname(fileURLToPath(import.meta.url))

async function readWorkspaceVue(name) {
  return readFile(join(workspaceDir, name), 'utf8')
}

test('course content header no longer renders knowledge point tag row', async () => {
  const source = await readWorkspaceVue('ContentMiddle.vue')

  assert.doesNotMatch(source, /knowledge-point-row/)
  assert.doesNotMatch(source, /knowledge-point-tag/)
})

test('resource push page no longer renders contextual knowledge filter chips', async () => {
  const source = await readWorkspaceVue('ResourcePush.vue')

  assert.doesNotMatch(source, /rp-context-filter/)
  assert.doesNotMatch(source, /rp-context-chip/)
})
