import { getServiceUrl } from '../api';
import RequestService from '../httpRequest';

function send(path, method, callback, failCallback) {
    RequestService.sendRequest()
        .url(`${getServiceUrl()}/simulator${path}`)
        .method(method)
        .data({})
        .success(callback)
        .fail(failCallback || ((error) => console.error('Simulator request failed:', error)))
        .networkFail(failCallback || ((error) => console.error('Simulator network error:', error)))
        .send();
}

export default {
    getState(callback, failCallback) {
        send('', 'GET', callback, failCallback);
    },
    start(callback, failCallback) {
        send('/start', 'POST', callback, failCallback);
    },
    stop(callback, failCallback) {
        send('/stop', 'POST', callback, failCallback);
    },
    startRequest(callback, failCallback) {
        send('/request', 'POST', callback, failCallback);
    },
    processing(callback, failCallback) {
        send('/processing', 'POST', callback, failCallback);
    },
    speaking(callback, failCallback) {
        send('/speaking', 'POST', callback, failCallback);
    },
    playbackComplete(callback, failCallback) {
        send('/playback-complete', 'POST', callback, failCallback);
    },
    disconnect(callback, failCallback) {
        send('/disconnect', 'POST', callback, failCallback);
    },
    recover(callback, failCallback) {
        send('/recover', 'POST', callback, failCallback);
    },
    error(callback, failCallback) {
        send('/error', 'POST', callback, failCallback);
    },
};
