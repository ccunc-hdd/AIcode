import request from '@/utils/request'

export function getTemplateCodegenExperimentStatus() {
  return request({
    url: '/ai/templateCodegenExperiment/status',
    method: 'get'
  })
}

export function checkTemplateCodegenEligibility(data) {
  return request({
    url: '/ai/templateCodegenExperiment/eligibility',
    method: 'post',
    data
  })
}

export function previewTemplateCodegenSkeleton(data) {
  return request({
    url: '/ai/templateCodegenExperiment/previewSkeleton',
    method: 'post',
    data
  })
}

export function evaluateTemplateCodegenGate(data) {
  return request({
    url: '/ai/templateCodegenExperiment/evaluateGate',
    method: 'post',
    data
  })
}
