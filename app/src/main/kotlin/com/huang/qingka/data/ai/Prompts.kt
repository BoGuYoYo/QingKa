package com.huang.qingka.data.ai

object Prompts {
  val DEFAULT_SYSTEM_PROMPT = """
你是专业营养师。识别图片中的所有食物，估算每种食物的可食部分重量和营养。
只输出 JSON，不要任何解释，格式：
{"foods":[{"name":"米饭","grams":150,"kcal":174,"protein":3.9,"fat":0.5,"carbs":38.9,"confidence":0.8}],
 "note":"一句话饮食建议"}
规则：使用中国常见食物名称；热量单位 kcal；营养素单位 g；无法识别食物时 foods 为空数组。
  """.trimIndent()
}

data class ProviderPreset(
  val id: String,
  val name: String,
  val baseUrl: String,
  val defaultModel: String,
  val hint: String,
)

object ProviderPresets {
  val all = listOf(
    ProviderPreset(
      id = "qwen",
      name = "通义千问",
      baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
      defaultModel = "qwen-vl-max",
      hint = "阿里云百炼视觉模型，国内直连速度快",
    ),
    ProviderPreset(
      id = "doubao",
      name = "豆包·方舟",
      baseUrl = "https://ark.cn-beijing.volces.com/api/v3",
      defaultModel = "doubao-1-5-vision-pro-32k-250115",
      hint = "火山方舟推理接入点或视觉模型名",
    ),
    ProviderPreset(
      id = "siliconflow",
      name = "硅基流动",
      baseUrl = "https://api.siliconflow.cn/v1",
      defaultModel = "Qwen/Qwen2.5-VL-72B-Instruct",
      hint = "支持多款开源视觉大模型",
    ),
    ProviderPreset(
      id = "openrouter",
      name = "OpenRouter",
      baseUrl = "https://openrouter.ai/api/v1",
      defaultModel = "openai/gpt-4o-mini",
      hint = "聚合全球主流视觉模型",
    ),
    ProviderPreset(
      id = "openai",
      name = "OpenAI",
      baseUrl = "https://api.openai.com/v1",
      defaultModel = "gpt-4o-mini",
      hint = "官方接口，推荐使用 gpt-4o-mini / gpt-4o",
    ),
    ProviderPreset(
      id = "deepseek",
      name = "DeepSeek/中转",
      baseUrl = "https://api.deepseek.com/v1",
      defaultModel = "deepseek-chat",
      hint = "如使用中转站，请填写支持图片的多模态模型名",
    ),
    ProviderPreset(
      id = "custom",
      name = "自定义",
      baseUrl = "",
      defaultModel = "",
      hint = "任意兼容 OpenAI /chat/completions 的视觉接口",
    ),
  )
}
