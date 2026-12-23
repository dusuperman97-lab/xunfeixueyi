export function createPracticeSubmitController({
  submit,
  now = () => Date.now(),
  random = () => Math.random()
}) {
  let submitting = false
  let idempotencyKey = ''

  function ensureKey() {
    if (idempotencyKey) {
      return idempotencyKey
    }
    idempotencyKey = `practice-${now()}-${Math.floor(random() * 0x100000000)
      .toString(16)
      .padStart(8, '0')}`
    return idempotencyKey
  }

  function submitOnce(payload) {
    if (submitting) {
      return {
        duplicate: true
      }
    }

    submitting = true
    const key = ensureKey()
    return Promise.resolve(submit({ ...payload, idempotencyKey: key })).finally(() => {
      submitting = false
    })
  }

  return {
    submitOnce,
    isSubmitting: () => submitting,
    getIdempotencyKey: ensureKey,
    resetKey: () => {
      idempotencyKey = ''
    }
  }
}
