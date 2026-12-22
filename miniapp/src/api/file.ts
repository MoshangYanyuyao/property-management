import { uploadFile } from '@/utils/request'

/** 上传单张图片，返回后端文件地址（/uploads/xxx.png） */
export function uploadImage(filePath: string) {
  return uploadFile(filePath)
}
