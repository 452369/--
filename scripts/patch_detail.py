# -*- coding: utf-8 -*-
import io

p = 'D:/User/Files/WorkeSpace/DSHarness/毕设/frontend/player/src/views/ScriptDetailView.vue'
s = io.open(p, encoding='utf-8').read()

# 1) Hero 叠一层紫色环境光
old = """.detail__hero::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(11, 11, 18, 0.42) 0%, rgba(11, 11, 18, 0.82) 62%, var(--c-bg-base) 100%);
  pointer-events: none;
}"""
new = """.detail__hero::after {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(88% 58% at 18% -6%, rgba(168, 85, 247, 0.2) 0%, rgba(168, 85, 247, 0) 58%),
    var(--g-hero-veil);
  pointer-events: none;
}"""
assert old in s
s = s.replace(old, new)

# 2) 参数条：实色卡 + 更大数字
old = """.detail__specs {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin: 0;
  padding: var(--sp-3) 0;
  list-style: none;
  border-radius: var(--r-lg);
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid var(--c-border);
}"""
new = """.detail__specs {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin: 0;
  padding: var(--sp-4) 0;
  list-style: none;
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
}"""
assert old in s
s = s.replace(old, new)

s = s.replace(""".detail__specs li + li {
  border-left: 1px solid var(--c-border);
}""",
""".detail__specs li + li {
  border-left: 1px solid var(--c-border-subtle);
}""")

s = s.replace(""".detail__spec-value {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);""",
""".detail__spec-value {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
  letter-spacing: -0.2px;""")

# 3) 价格区：实色卡 + 主数字放大
old = """.detail__price {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--sp-4);
  border-radius: var(--r-lg);
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid var(--c-border);
}"""
new = """.detail__price {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-4);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
}"""
assert old in s
s = s.replace(old, new)

s = s.replace(""".detail__price-now,
.detail__bar-now {
  display: flex;
  align-items: baseline;
  gap: 1px;
  margin: 0;
  color: var(--c-accent);
}""",
""".detail__price-now,
.detail__bar-now {
  display: flex;
  align-items: baseline;
  gap: 1px;
  margin: 0;
  color: var(--c-text-primary);
}""")

s = s.replace(""".detail__price-symbol,
.detail__bar-symbol {
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
}""",
""".detail__price-symbol,
.detail__bar-symbol {
  font-size: var(--fs-base);
  font-weight: var(--fw-medium);
  color: var(--c-text-secondary);
}""")

s = s.replace(""".detail__price-now b {
  font-size: var(--fs-2xl);
  font-weight: var(--fw-bold);
  letter-spacing: -0.5px;
  font-variant-numeric: tabular-nums;
}""",
""".detail__price-now b {
  font-size: var(--fs-3xl);
  font-weight: var(--fw-bold);
  letter-spacing: -1px;
  font-variant-numeric: tabular-nums;
}""")

# 4) 时段卡：实色底 + 可约状态描边
old = """.slot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--sp-4);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  transition: border-color var(--d-fast) var(--ease-out);
}"""
new = """.slot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--sp-4);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
  transition:
    border-color var(--d-fast) var(--ease-out),
    background var(--d-fast) var(--ease-out);
}

.slot:not(.is-disabled):active {
  border-color: var(--c-border-brand);
  background: var(--c-bg-raised);
}"""
assert old in s
s = s.replace(old, new)

# 5) 剧评 / 链接卡：统一实色底
s = s.replace("""  padding: var(--sp-3);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
}

.review__head {""",
"""  padding: var(--sp-3);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
}

.review__head {""")

s = s.replace("""  border-radius: var(--r-lg);
  border: 1px solid var(--c-border);
  background: rgba(255, 255, 255, 0.03);
  color: var(--c-text-secondary);""",
"""  border-radius: var(--r-lg);
  border: 1px solid var(--c-border-subtle);
  background: var(--c-bg-elevated);
  color: var(--c-text-secondary);""")

# 6) 日期选择：选中态用实色而非发光
s = s.replace(""".day-item {
  flex-shrink: 0;
  min-width: 54px;
  padding: 7px 10px;
  border-radius: var(--r-md);
  border: 1px solid var(--c-border);
  background: rgba(255, 255, 255, 0.04);""",
""".day-item {
  flex-shrink: 0;
  min-width: 54px;
  padding: 7px 10px;
  border-radius: var(--r-md);
  border: 1px solid var(--c-border-subtle);
  background: var(--c-bg-elevated);""")

s = s.replace(""".day-item.is-active {
  border-color: var(--c-border-brand);
  background: var(--c-brand-soft);
  color: #ddd6fe;
  box-shadow: 0 0 0 1px rgba(124, 58, 237, 0.28);
}""",
""".day-item.is-active {
  border-color: var(--c-border-brand);
  background: var(--c-brand-soft-2);
  color: #ede9fe;
}""")

s = s.replace(""".day-item.is-active .day-item__date {
  color: #c4b5fd;
}""",
""".day-item.is-active .day-item__date {
  color: #ddd6fe;
}""")

# 7) 标签色对齐新品牌紫
s = s.replace(""".detail__tag--cat {
  color: #ddd6fe;
  background: rgba(124, 58, 237, 0.22);
  border-color: rgba(124, 58, 237, 0.42);
}""",
""".detail__tag--cat {
  color: #e9d5ff;
  background: var(--c-brand-soft-2);
  border-color: var(--c-border-brand);
}""")

# 8) 难度点渐变对齐
s = s.replace("""  background: linear-gradient(135deg, var(--c-brand) 0%, var(--c-magenta) 100%);""",
"""  background: var(--g-brand);""")

# 9) 时段剩余名额
old_tpl = """              <div class="slot__main">
                <p class="slot__name">{{ slot.timeSlotName || slot.name || '时段' }}</p>
                <p class="slot__time num">{{ slotTime(slot) }}</p>
                <p v-if="slot.available === false" class="slot__reason">
                  <van-icon name="close" size="10" />
                  {{ slot.reason || '该时段已被占用' }}
                </p>
              </div>"""
new_tpl = """              <div class="slot__main">
                <p class="slot__name">{{ slot.timeSlotName || slot.name || '时段' }}</p>
                <p class="slot__time num">{{ slotTime(slot) }}</p>
                <p v-if="slot.available === false" class="slot__reason">
                  <van-icon name="close" size="10" />
                  {{ slot.reason || '该时段已被占用' }}
                </p>
                <p v-else-if="slot.remaining != null" class="slot__left num">
                  剩余 {{ slot.remaining }} 个名额
                </p>
              </div>"""
assert old_tpl in s
s = s.replace(old_tpl, new_tpl)

s = s.replace(""".slot__reason {
  display: flex;
  align-items: center;
  gap: 3px;
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-warning);
}""",
""".slot__reason {
  display: flex;
  align-items: center;
  gap: 3px;
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-warning);
}

.slot__left {
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-success);
}""")

io.open(p, 'w', encoding='utf-8').write(s)
print('detail patched')
