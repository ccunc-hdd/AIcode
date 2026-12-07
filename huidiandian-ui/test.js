import { createRouter, createMemoryHistory } from 'vue-router'

const routes = []
const router = createRouter({ history: createMemoryHistory(), routes })

const aliasedRoute = {
  path: '/',
  component: {},
  name: '',
  alias: ['/app/:appKey'],
  children: [
    {
      path: 'index',
      name: 'Index',
      component: {},
      alias: ['/app/:appKey/index']
    }
  ]
}

try {
  let rem = router.addRoute(aliasedRoute)
  // console.log("addRoute success")
} catch (e) {
  // console.log("addRoute exploded", e)
}

router.push('/index').then(() => {
  // console.log("Matched index length:", router.currentRoute.value.matched.length)
})
