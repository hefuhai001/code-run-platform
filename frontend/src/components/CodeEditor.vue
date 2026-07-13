<script setup lang="ts">
import { ref, watch, onMounted, onBeforeUnmount } from 'vue'
import { basicSetup } from 'codemirror'
import { EditorView, keymap } from '@codemirror/view'
import { EditorState } from '@codemirror/state'
import { indentWithTab } from '@codemirror/commands'
import { cpp } from '@codemirror/lang-cpp'
import { java } from '@codemirror/lang-java'
import { javascript } from '@codemirror/lang-javascript'
import { python } from '@codemirror/lang-python'
import { rust } from '@codemirror/lang-rust'
import { go } from '@codemirror/lang-go'
import { oneDark } from '@codemirror/theme-one-dark'

const props = defineProps<{
  modelValue: string
  language: string
  readonly?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const editorContainer = ref<HTMLElement | null>(null)
let view: EditorView | null = null

function getLanguageExtension(language: string) {
  const lang = language.toLowerCase()
  if (lang === 'c' || lang === 'cpp') return cpp()
  if (lang === 'java') return java()
  if (lang === 'javascript') return javascript()
  if (lang === 'python') return python()
  if (lang === 'rust') return rust()
  if (lang === 'go') return go()
  return python()
}

function createState(value: string) {
  return EditorState.create({
    doc: value,
    extensions: [
      basicSetup,
      oneDark,
      getLanguageExtension(props.language),
      keymap.of([indentWithTab]),
      EditorView.updateListener.of((update) => {
        if (update.docChanged) {
          emit('update:modelValue', update.state.doc.toString())
        }
      }),
      EditorView.theme({
        '&': { height: '100%' },
        '.cm-scroller': { overflow: 'auto' },
      }),
      EditorView.editable.of(!props.readonly),
    ],
  })
}

onMounted(() => {
  if (!editorContainer.value) return
  view = new EditorView({
    state: createState(props.modelValue),
    parent: editorContainer.value,
  })
})

watch(() => props.modelValue, (newValue) => {
  if (view && newValue !== view.state.doc.toString()) {
    view.dispatch({
      changes: { from: 0, to: view.state.doc.length, insert: newValue },
    })
  }
})

watch(() => props.language, () => {
  if (!view) return
  view.setState(createState(view.state.doc.toString()))
})

watch(() => props.readonly, (readonly) => {
  if (!view) return
  // @ts-ignore
  view.dispatch({ effects: EditorView.editable.of(!readonly) })
})

onBeforeUnmount(() => {
  view?.destroy()
  view = null
})
</script>

<template>
  <div ref="editorContainer" class="h-full w-full rounded-lg overflow-hidden border border-gray-200 dark:border-gray-700" />
</template>
