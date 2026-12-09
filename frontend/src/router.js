import { createRouter, createWebHistory } from 'vue-router'
import HomeView from './views/HomeView.vue'
import LearnView from './views/LearnView.vue'
import AddWordView from './views/AddWordView.vue'
import FlashcardsView from './views/FlashcardsView.vue'
import PracticeView from './views/PracticeView.vue'
import ResultsView from './views/ResultsView.vue'
import QuizView from './views/QuizView.vue'
import ScrambleView from './views/ScrambleView.vue'
import MatchingView from './views/MatchingView.vue'
import HangmanView from './views/HangmanView.vue'
import FillBlankView from './views/FillBlankView.vue'
import NotFoundView from './views/NotFoundView.vue'

// Every screen of the app. Changing screens only swaps the component; the page never reloads.
// The same paths are listed in SpaController.java, so pressing F5 on any of them still works.
const routes = [
  { path: '/', component: HomeView, meta: { title: 'Home' } },
  { path: '/learn', component: LearnView, meta: { title: 'Word List' } },
  { path: '/learn/add', component: AddWordView, meta: { title: 'Add a Word' } },
  { path: '/learn/flashcards', component: FlashcardsView, meta: { title: 'Flashcards' } },
  { path: '/practice', component: PracticeView, meta: { title: 'Choose your words' } },
  { path: '/practice/results', component: ResultsView, meta: { title: 'Your results' } },
  { path: '/games/quiz', component: QuizView, meta: { title: 'Meaning Quiz' } },
  { path: '/games/scramble', component: ScrambleView, meta: { title: 'Word Scramble' } },
  { path: '/games/matching', component: MatchingView, meta: { title: 'Match Up' } },
  { path: '/games/hangman', component: HangmanView, meta: { title: 'Hangman' } },
  { path: '/games/fillblank', component: FillBlankView, meta: { title: 'Fill in the Blank' } },
  { path: '/:pathMatch(.*)*', component: NotFoundView, meta: { title: 'Not found' } }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.afterEach(to => {
  document.title = `${to.meta.title ?? 'WordWise'} · WordWise`
})

export default router
