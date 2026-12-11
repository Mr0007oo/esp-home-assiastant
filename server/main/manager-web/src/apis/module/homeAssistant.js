import { getServiceUrl } from '../api';
import RequestService from '../httpRequest';

function send(path, method, data, callback, failCallback) {
    RequestService.sendRequest()
        .url(`${getServiceUrl()}/homeassistant${path}`)
        .method(method)
        .data(data || {})
        .success(callback)
        .fail(failCallback || ((error) => console.error('Home Assistant request failed:', error)))
        .networkFail(failCallback || ((error) => console.error('Home Assistant network error:', error)))
        .send();
}

export default {
    getState(callback, failCallback) {
        send('', 'GET', {}, callback, failCallback);
    },
    connectMock(callback, failCallback) {
        send('/mock/connect', 'POST', {}, callback, failCallback);
    },
    disconnect(callback, failCallback) {
        send('/disconnect', 'POST', {}, callback, failCallback);
    },
    unavailable(callback, failCallback) {
        send('/unavailable', 'POST', {}, callback, failCallback);
    },
    recover(callback, failCallback) {
        send('/recover', 'POST', {}, callback, failCallback);
    },
    error(callback, failCallback) {
        send('/error', 'POST', {}, callback, failCallback);
    },
    recoverError(callback, failCallback) {
        send('/error/recover', 'POST', {}, callback, failCallback);
    },
    getEntities(callback, failCallback) {
        send('/entities', 'GET', {}, callback, failCallback);
    },
    getEntity(entityId, callback, failCallback) {
        send(`/entities/${encodeURIComponent(entityId)}`, 'GET', {}, callback, failCallback);
    },
    submitIntent(intent, callback, failCallback) {
        send('/intents', 'POST', { intent }, callback, failCallback);
    },
};
