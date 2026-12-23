import test from 'node:test'
import assert from 'node:assert/strict'

import {
  createProfileGuidanceController,
  shouldShowProfileGuidance
} from '../src/utils/profileGuidance.js'

test('shouldShowProfileGuidance appears only when profile is missing and not dismissed', () => {
  assert.equal(
    shouldShowProfileGuidance({
      currentUser: {
        profileStatus: '画像待生成'
      },
      profile: null
    }, false),
    true
  )
  assert.equal(
    shouldShowProfileGuidance({
      currentUser: {
        profileStatus: '已生成画像'
      },
      profile: {
        status: '已生成'
      }
    }, false),
    false
  )
  assert.equal(
    shouldShowProfileGuidance({
      currentUser: {
        profileStatus: '画像待生成'
      }
    }, true),
    false
  )
})

test('createProfileGuidanceController stores dismissal in mini program storage', () => {
  const values = new Map()
  const controller = createProfileGuidanceController({
    storage: {
      getItem: (key) => values.get(key),
      setItem: (key, value) => values.set(key, value)
    }
  })

  assert.equal(controller.isDismissed(), false)
  controller.dismiss()
  assert.equal(values.get('profileGuidanceDismissed'), '1')
  assert.equal(controller.isDismissed(), true)
})
