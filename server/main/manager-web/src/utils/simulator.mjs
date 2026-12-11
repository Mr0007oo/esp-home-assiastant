export function formatSimulatorConnectivity(connectivity) {
    const labels = {
        simulated: 'Simulated',
        connected: 'Connected',
        disconnected: 'Disconnected',
        unavailable: 'Unavailable',
        error: 'Error',
    };
    return labels[String(connectivity || '').toLowerCase()] || 'Unavailable';
}

export function formatSimulatorActivity(activity) {
    const labels = {
        idle: 'Idle',
        listening: 'Listening',
        processing: 'Processing',
        speaking: 'Speaking',
    };
    return labels[String(activity || '').toLowerCase()] || 'Idle';
}

export function isSimulatorState(state) {
    return Boolean(state && state.physicalDevice === false);
}

export function normalizeSimulatorApiResponse(response) {
    const body = response && response.data !== undefined ? response.data : response;
    if (!body || (body.code !== 0 && body.code !== 'success')) {
        throw new Error((body && body.msg) || 'Simulator API returned an error');
    }
    if (!isSimulatorState(body.data)) {
        throw new Error('The API did not identify this result as a software simulation');
    }
    return body.data;
}

export function formatSimulatorApiError(error) {
    if (!error) return 'Simulator API request failed';
    if (typeof error === 'string') return error;
    if (error.data && error.data.msg) return error.data.msg;
    if (error.msg) return error.msg;
    if (error.message) return error.message;
    return 'Simulator API request failed';
}
