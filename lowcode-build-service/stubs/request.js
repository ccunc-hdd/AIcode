/**
 * Build-time stub for @/utils/request
 * At runtime, the host application provides the real request module via Module Federation shared scope.
 * This file is only used during the build service compilation phase.
 */

// Re-export a placeholder function - will be replaced by the real module at runtime
const request = function (config) {
    // At build time, this is just a stub.
    // At runtime, the actual request utility from the host app is used via federation shared scope.
    return Promise.reject(new Error('request stub should be replaced by federation shared module at runtime'));
};

export default request;
