export function normalizeDigitalHumanTicket(ticketResponse) {
  if (!ticketResponse) {
    return createTextFallback()
  }

  const ticket = ticketResponse.sceneId || ticketResponse.ticket || ''

  if (!ticket) {
    return createTextFallback(ticketResponse.unavailableReason)
  }

  return {
    ...ticketResponse,
    available: true,
    ticket,
    expiresAt: ticketResponse.expiresAt || '',
    mode: 'ticket'
  }
}

function createTextFallback(reason = '短期播放票据暂不可用，已切换文本讲解。') {
  return {
    available: false,
    ticket: '',
    expiresAt: '',
    mode: 'text',
    unavailableReason: reason
  }
}
