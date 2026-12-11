import { getServiceUrl } from '../api';
import RequestService from '../httpRequest';

function send(path, method, data, callback, failCallback) {
    RequestService.sendRequest()
        .url(`${getServiceUrl()}/openclaw${path}`)
        .method(method)
        .data(data || {})
        .success(callback)
        .fail(failCallback)
        .networkFail(failCallback)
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
    timeout(callback, failCallback) {
        send('/timeout', 'POST', {}, callback, failCallback);
    },
    submitRequest(request, callback, failCallback) {
        send('/requests', 'POST', { request }, callback, failCallback);
    },
};
