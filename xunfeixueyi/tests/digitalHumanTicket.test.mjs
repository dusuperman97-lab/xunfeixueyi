import test from 'node:test'
import assert from 'node:assert/strict'

import { normalizeDigitalHumanTicket } from '../src/utils/digitalHumanTicket.js'

test('normalizeDigitalHumanTicket keeps backend ticket fields', () => {
  assert.deepEqual(
    normalizeDigitalHumanTicket({
      ticket: 'short-ticket',
      expiresAt: '2026-07-29T16:00:00+08:00',
      appsecret: 'server-field'
    }),
    {
      available: true,
      ticket: 'short-ticket',
      expiresAt: '2026-07-29T16:00:00+08:00',
      appsecret: 'server-field',
      mode: 'ticket'
    }
  )
})

test('normalizeDigitalHumanTicket returns text fallback when ticket is unavailable', () => {
  assert.deepEqual(normalizeDigitalHumanTicket(null), {
    available: false,
    ticket: '',
    expiresAt: '',
    mode: 'text',
    unavailableReason: '短期播放票据暂不可用，已切换文本讲解。'
  })
})
