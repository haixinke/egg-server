Component({
  properties: {
    avatarUrl: { type: String, value: '' },
    size: { type: Number, value: 96 },
    name: { type: String, value: '' },
    element: { type: String, value: '' },
  },

  methods: {
    onTap() {
      this.triggerEvent('tap')
    },
  },
})
