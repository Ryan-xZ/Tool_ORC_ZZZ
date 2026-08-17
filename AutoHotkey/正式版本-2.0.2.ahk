#Requires AutoHotkey v2.0.2
#SingleInstance Force
SetMouseDelay -1
SetKeyDelay -1

; ==============================================
; 【全局配置区，所有参数统一在此修改】
; ==============================================
; 业务数据配置（取自表格）
global ENABLE_SCREENSHOT := true    ; true开启截图 / false仅点击不截图
global DRIVER_TOTAL    := 506       ; 总驱动数量
global DRIVER_PER_ROW  := 9         ; 单行固定驱动数量

; 延时配置（单位：毫秒）
global CLICK_DELAY      := 1000     ; 普通点击后等待默认1000
global SCROLL_WAIT_DELAY:= 800      ; 点击第四行触发界面自动滚动后的等待时间默认800
global SCREENSHOT_DELAY := 500      ; 截图后等待

; 界面坐标配置
global DRIVER_X_ARR := [160, 300, 430, 560, 700, 840, 980, 1110, 1240]
global Y_ROW1 := 260    ; 初始第一行
global Y_ROW2 := 440    ; 初始第二行
global Y_ROW3 := 610    ; 滚动后可视第三行（循环截图行）
global Y_ROW4 := 780    ; 点击该行首个点位触发界面自动上滚

; 自动计算循环轮次、末行剩余点位数量
global LOOP_CYCLE_NUM := Floor(DRIVER_TOTAL / DRIVER_PER_ROW) - 3
global LAST_REMAIN_NUM := Mod(DRIVER_TOTAL, DRIVER_PER_ROW)

; ==============================================
; 通用函数：单点点击+可选截图，ESC中断返回false
; ==============================================
ClickShotPoint(x, y) {
    if GetKeyState("Esc", "P")
        return false
    Click(x, y)
    Sleep CLICK_DELAY
    if GetKeyState("Esc", "P")
        return false
    if ENABLE_SCREENSHOT {
        Send "#{PrintScreen}"
        Sleep SCREENSHOT_DELAY
    }
    return true
}

; 完整遍历一整行所有9个点位
RunFullRowClick(yTarget) {
    for xPos in DRIVER_X_ARR {
        if !ClickShotPoint(xPos, yTarget)
            return false
    }
    return true
}

; 仅遍历前N个点位，用于最后一行补齐剩余驱动
RunPartialRowClick(yTarget, takeNum) {
    Loop takeNum {
        index := A_Index
        if !ClickShotPoint(DRIVER_X_ARR[index], yTarget)
            return false
    }
    return true
}

; 任务结束弹窗统一封装
TaskEndTip(text) {
    MsgBox text, "任务结束提示", 0x40
}

; ==============================================
; 主执行流程
; ==============================================
MainTask() {
    tipContent := "任务即将启动`n总驱动数：" DRIVER_TOTAL "`n滚动循环轮次：" LOOP_CYCLE_NUM "`n末行需补点数量：" LAST_REMAIN_NUM "`n按下ESC可随时终止"
    MsgBox tipContent, "任务确认", 0x40

    ; ---------- 阶段1：初始固定三行完整点击 ----------
    if !RunFullRowClick(Y_ROW1)
        return TaskEndTip("任务已手动ESC终止")
    if !RunFullRowClick(Y_ROW2)
        return TaskEndTip("任务已手动ESC终止")
    if !RunFullRowClick(Y_ROW3)
        return TaskEndTip("任务已手动ESC终止")

    ; ---------- 阶段2：循环滚动采集 ----------
    ; 点击第四行首点 → 界面自动上滚一行 → 新第三行整行点击
    Loop LOOP_CYCLE_NUM {
        if GetKeyState("Esc", "P")
            return TaskEndTip("任务已手动ESC终止")
        
        Click(DRIVER_X_ARR[1], Y_ROW4)
        Sleep SCROLL_WAIT_DELAY
        
        if GetKeyState("Esc", "P")
            return TaskEndTip("任务已手动ESC终止")
        
        if !RunFullRowClick(Y_ROW3)
            return TaskEndTip("任务已手动ESC终止")
    }

    ; ---------- 阶段3：补齐最后不足一行的剩余驱动 ----------
    ; 修复：最后一行直接在第4行点击，不再尝试滚动（末尾无更多内容，滚动无效）
    if LAST_REMAIN_NUM > 0 {
        RunPartialRowClick(Y_ROW4, LAST_REMAIN_NUM)
    }

    TaskEndTip("全部采集流程执行完成！")
}

; F1热键启动任务
F1::MainTask()