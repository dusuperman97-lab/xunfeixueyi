import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

const homePageSource = readFileSync(new URL('../src/pages/home/index.vue', import.meta.url), 'utf8')

test('home page does not require the external utils homeDashboard module at mini program runtime', () => {
  assert.doesNotMatch(homePageSource, /from ['"]\.\.\/\.\.\/utils\/homeDashboard\.js['"]/)
  assert.match(homePageSource, /from ['"]\.\/dashboard\.js['"]/)
})
