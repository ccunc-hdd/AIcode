import axios from 'axios';

const fetcher = axios;
const API_PREFIX = '/api/lc/page';

export interface LowCodePage {
    id?: string;
    pageName: string;
    icon?: string;
    pagePath: string;
    pageCode?: string;
    schema?: any;
    status?: number;
    remark?: string;
}

export const fetchPages = async (params: any = {}) => {
    return fetcher({
        url: `${API_PREFIX}/list`,
        method: 'get',
        data: params
    });
};

export const fetchPageDetail = async (id: string) => {
    return fetcher({
        url: `${API_PREFIX}/detail`,
        method: 'get',
        data: { id }
    });
};

export const savePage = async (data: LowCodePage) => {
    return fetcher({
        url: `${API_PREFIX}/save`,
        method: 'post',
        data
    });
};

export const updatePage = async (data: LowCodePage) => {
    return fetcher({
        url: `${API_PREFIX}/update`,
        method: 'put',
        data
    });
};

export const deletePage = async (id: string) => {
    return fetcher({
        url: `${API_PREFIX}/delete`,
        method: 'delete',
        data: { id }
    });
};
