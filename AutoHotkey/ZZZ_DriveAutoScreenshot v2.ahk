#Requires AutoHotkey v2.0
; ==============================================
; 脚本名称：绝区零驱动盘批量自动截图工具
; 功能：按固定坐标依次点击驱动盘点位，每次点击后自动Win截图
; 启动热键：F1
; 终止热键：ESC（任意时刻按下立刻终止全部流程）
; AHK版本：v2.0
; ==============================================

; 全局延时配置，统一修改此处即可调整所有等待时长
global CLICK_DELAY := 1000    ; 点击后等待毫秒
global SCREENSHOT_DELAY := 500
; 左键点击+自动截图封装函数
ClickWithScreenshot(x, y) {
    ; 每次操作前先检测ESC，随时可退出
    if GetKeyState("Esc", "P")
        return false
    Click(x, y)
    Sleep CLICK_DELAY
    
    if GetKeyState("Esc", "P")
        return false
    Send "#{PrintScreen}" ; Win+Shift+PrintScreen 截图
    Sleep SCREENSHOT_DELAY
    return true
}

; 批量点位循环执行函数
BatchClickScreenshot() {
    MsgBox "绝区零驱动盘截图任务开始！按ESC随时终止", "提示", 0x40
    ; 第一排坐标 (y=260)
    row1 := [160, 300, 430, 560, 700, 840, 980, 1110, 1240]
    ; 第二排坐标 (y=440)
    row2 := [160, 300, 430, 560, 700, 840, 980, 1110, 1240]
    ; 第三排坐标 (y=610)
    row3 := [160, 300, 430, 560, 700, 840, 980, 1110, 1240]

    ; 先执行前三排一次性点位点击截图
    for x in row1 {
        if !ClickWithScreenshot(x, 260)
            return
    }
    for x in row2 {
        if !ClickWithScreenshot(x, 440)
            return
    }
    for x in row3 {
        if !ClickWithScreenshot(x, 610)
            return
    }

    ; 无限循环区域：反复点击底部160,780 + 第三排全部点位
    Loop {
        ; 点击底部固定点位
        if GetKeyState("Esc", "P")
            break
        Click(160, 780)
        Sleep CLICK_DELAY

        ; 循环遍历第三排所有点位
        for x in row3 {
            if !ClickWithScreenshot(x, 610)
                return
        }
    }
    MsgBox "任务已手动终止", "完成", 0x40
}

; 启动热键 F1
F1::BatchClickScreenshot()