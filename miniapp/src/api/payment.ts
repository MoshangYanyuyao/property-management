import { http } from '@/utils/request'
import type { MockCallbackResult, OnlinePaymentResult } from '@/types'

/** 创建在线支付订单，返回模拟支付的参数 */
export function createOnlinePayment(billId: number, amount: number) {
  return http.post<OnlinePaymentResult>(
    '/payments/online',
    { billId, amount },
    { loading: true, loadingText: '创建订单' }
  )
}

/**
 * 模拟微信支付回调，完成支付闭环
 * 演示环境小程序端在用户确认支付后主动调用该接口
 */
export function mockPayCallback(paymentNo: string, amount: number, callbackTime: string) {
  return http.post<MockCallbackResult>(
    '/payments/mock-callback',
    { paymentNo, amount, status: 'SUCCESS', callbackTime },
    { loading: true, loadingText: '支付确认中' }
  )
}
