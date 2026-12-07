<template>
  <i v-if="isFontAwesome" :class="['svg-icon', iconClass, className]" :style="{ color: color }" aria-hidden="true"></i>
  <svg v-else :class="svgClass" aria-hidden="true">
    <use :xlink:href="iconName" :fill="color" />
  </svg>
</template>

<script>
import { computed, defineComponent } from 'vue'

export default defineComponent({
  props: {
    iconClass: {
      type: String,
      required: true
    },
    className: {
      type: String,
      default: ''
    },
    color: {
      type: String,
      default: ''
    },
  },
  setup(props) {
    const isFontAwesome = computed(() => {
      const name = props.iconClass || '';
      return name.startsWith('fa-') || name.startsWith('fas ') || name.startsWith('fab ') || name.startsWith('far ') || name.startsWith('fa ')
    })

    return {
      isFontAwesome,
      iconName: computed(() => {
        return `#icon-${props.iconClass}`
      }),
      svgClass: computed(() => {
        if (props.className) {
          return `svg-icon ${props.className}`
        }
        return 'svg-icon'
      })
    }
  }
})
</script>

<style scope lang="scss">
.sub-el-icon,
.nav-icon {
  display: inline-block;
  font-size: 15px;
  margin-right: 12px;
  position: relative;
}

.svg-icon {
  width: 1em;
  height: 1em;
  position: relative;
  fill: currentColor;
  vertical-align: -2px;
}
</style>
