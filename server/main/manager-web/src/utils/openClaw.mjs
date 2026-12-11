export function normalizeApiResponse(response) {
    const body = response && response.data !== undefined ? response.data : response;
    if (!body || (body.code !== 0 && body.code !== 'success')) {
        throw new Error((body && body.msg) || 'Provider API returned an error');
    }
    return body.data;
}

export function isMockOpenClawState(state) {
    return Boolean(state && state.mode === 'MOCK' && state.realConnection === false);
}

export function formatProviderError(error) {
    if (!error) return 'Provider API request failed';
    if (typeof error === 'string') return error;
    if (error.data && error.data.msg) return error.data.msg;
    if (error.msg) return error.msg;
    if (error.message) return error.message;
    return 'Provider API request failed';
}
