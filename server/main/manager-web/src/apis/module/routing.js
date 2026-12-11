import { getServiceUrl } from '../api';
import RequestService from '../httpRequest';

export default {
    submitRequest(request, callback, failCallback) {
        RequestService.sendRequest()
            .url(`${getServiceUrl()}/routing`)
            .method('POST')
            .data({ request })
            .success(callback)
            .fail(failCallback)
            .networkFail(failCallback)
            .send();
    },
};
