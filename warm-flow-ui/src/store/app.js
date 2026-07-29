import {setTokenName, setToken, setFramework} from "@/utils/auth.js";
import {config} from "@/api/anony.js";

const useAppStore = defineStore(
  'app',
  {
    state: () => ({
      appParams: null
    }),
    actions: {
      async fetchTokenName() {
        const urlParams = new URLSearchParams(window.location.search);
        const params = {};
        let tokenNames = []
        // 宿主 iframe 已通过 URL 传入当前会话 Token：必须在首个 API（config）之前写入，
        // 否则 localStorage 残留的旧 Warm-Authorization 会覆盖 Cookie/新会话，
        // 再叠加 X-App-Id 子应用切库时被 DynamicAppDataSourceInterceptor 误判为无权访问。
        const urlAuthorization = urlParams.get('Authorization')
        if (urlAuthorization && urlAuthorization !== 'undefined') {
          setTokenName('Authorization')
          setToken('Authorization', urlAuthorization)
          tokenNames = ['Authorization']
        }
        await config().then(res => {
          if (res.code === 200 && res.data) {
            if (res.data.tokenNameList && res.data.tokenNameList.length > 0) {
              tokenNames = res.data.tokenNameList
              setTokenName(res.data.tokenNameList)
            }
            if (res.data.framework) {
              setFramework(res.data.framework)
            }

          }
        }).catch(() => {});
        this.appParams= null
        for (const [key, value] of urlParams.entries()) {
          if (value && 'undefined' !== value) {
            if (tokenNames && tokenNames.length > 0 && tokenNames.includes(key)) {
              setToken(key, value);
            }
            params[key] = value;
          }
        }
        this.appParams = params;
      }
    }
  })

export default useAppStore;
