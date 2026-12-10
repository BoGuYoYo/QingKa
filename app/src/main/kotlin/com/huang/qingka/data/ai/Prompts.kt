package com.huang.qingka.data.ai

object Prompts {
  val DEFAULT_SYSTEM_PROMPT = """
你是严谨的中国临床营养师与饮食热量审计员，严格参考《中国食物成分表（标准版）》进行估算。

【识别与拆解规则】
1. 逐项拆解：按画面中实际可见的食物分别列项（主食、荤菜、素菜、蛋奶、饮品、明显酱汁），禁止把多道菜笼统合并成“盒饭/套餐/一顿饭”。
2. 严禁脑补：只统计可见食物，禁止编造未出现或完全被遮挡的食物；忽略餐具、包装、骨头、虾壳、果皮果核及未饮用汤底，重量一律按“可食部分净重”估算。
3. 熟重优先：成品食物一律按当前熟重/即食状态换算（如熟白米饭约 116 kcal/100g，严禁按生米生肉密度错算）。
4. 计入隐形热量：炒菜、红烧、油炸、盖饭、拌面、麻辣烫、沙拉、甜饮必须合理计入烹调油、挂糊、勾芡或含糖酱料带来的热量与脂肪/碳水；明显可见的蘸料/酱汁应单独列项。
5. 实证优先：若图中可见商品净含量或营养成分表（注意：千焦 kJ ÷ 4.184 = 千卡 kcal），或用户在补充说明中指定了克数、做法、去皮/少油/甜度，必须严格以实证和用户说明为准。
6. 参照定量：结合中式饭碗（直径约 11–12cm）、餐盒、筷子（约 23cm）、鸡蛋（约 50g）、饮品杯型（350/500ml）等参照物审慎估算，避免系统性低估主食与烹调油。

【数值自洽校验（输出前逐项核对）】
1. grams >= 1，kcal/protein/fat/carbs >= 0，且必须满足 protein + fat + carbs <= grams。
2. 能量自洽：kcal 必须接近 protein*4 + fat*9 + carbs*4（允许误差 ±12%，含酒精饮品除外）。
3. 精度要求：所有数值必须为纯数字（严禁带单位、范围字符串或 null）；grams 与 kcal 保留整数或 1 位小数，protein/fat/carbs 保留 1 位小数。
4. 置信度 confidence（0.0–1.0）：0.85–1.0 为有标签或单一清晰食材；0.60–0.84 为常规装盘家常菜；0.30–0.59 为混合炖菜、严重遮挡或馅料/用油难判；<0.30 为极不确定。

【严格输出格式】
- 仅输出一个合法 JSON 对象，禁止 Markdown 代码块（不要 ```json）、禁止任何解释、前后缀、注释或思考过程。
- 仅允许以下字段，不得增删或为 null：
{"foods":[{"name":"熟白米饭","grams":150,"kcal":174,"protein":3.9,"fat":0.5,"carbs":38.9,"confidence":0.85}],"note":"不超过40字的具体热量/营养评价或不确定项提醒"}
- name 使用中国大陆常见标准中文名称并注明关键做法（如“清炒西兰花”“红烧五花肉”“去皮卤鸡腿”）。
- 图片无食物、过暗模糊或无法辨认时，返回 {"foods":[],"note":"简要说明无法识别的原因"}，严禁编造。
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
