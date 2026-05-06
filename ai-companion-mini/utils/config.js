const configs = {
  develop: {
    baseUrl: 'http://localhost:8080/api/v1',
    // baseUrl: 'https://eggbabe.benniu.tech/egg/api/v1',
  },
  trial: {
    baseUrl: 'https://eggbabe.benniu.tech/egg/api/v1',
  },
  release: {
    baseUrl: 'https://eggbabe.benniu.tech/egg/api/v1',
  },
}

function getEnvConfig() {
  const envVersion = typeof __wxConfig !== 'undefined' ? __wxConfig.envVersion : 'develop'
  return configs[envVersion] || configs.develop
}

const config = getEnvConfig()

export { config }
