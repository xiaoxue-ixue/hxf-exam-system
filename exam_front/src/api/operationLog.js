import request from '../utils/request'

export function pageOperationLogs(params) {
    return request.get('/operation-log/page', { params })
}
