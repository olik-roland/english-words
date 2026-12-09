// State shared by every screen: the practice path (chosen words, which games are done)
// and a one-time message to show on the next screen (like a "flash" message).
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from './api.js'

/** The learner's practice path as the server sent it last (see PracticeView in Dto.java). */
export const practice = ref(null)

export async function loadPractice() {
  practice.value = await api.get('/practice')
  return practice.value
}

export function setPractice(value) {
  practice.value = value
}

const flashMessage = ref(null)

/** Remembers a message for the next screen. */
export function flash(message) {
  flashMessage.value = message
}

/** Returns the message for this screen once, then forgets it. */
export function takeFlash() {
  const message = flashMessage.value
  flashMessage.value = null
  return message
}

/**
 * Loads and plays one game. Every answer returns the new game state and the practice path.
 * When the game is locked (409) the server says where to go instead, and we go there with its message.
 */
export function useGame(path) {
  const router = useRouter()
  const game = ref(null)
  const error = ref(null)
  const busy = ref(false)

  async function call(send) {
    if (busy.value) {
      return null
    }
    busy.value = true
    error.value = null
    try {
      const response = await send()
      game.value = response.game
      setPractice(response.practice)
      return response
    } catch (e) {
      if (e.status === 409 && e.body?.goTo) {
        flash(e.body.message)
        router.replace(e.body.goTo)
      } else {
        error.value = e.message
      }
      return null
    } finally {
      busy.value = false
    }
  }

  return {
    game,
    error,
    busy,
    load: () => call(() => api.get(path)),
    post: (action, body) => call(() => api.post(path + action, body))
  }
}
