/**
 * Ant Design Vue 主题变量覆盖（通过 <a-config-provider :theme="antdTheme"> 注入）
 * 取值与 src/styles/tokens.css 中的设计令牌一一对应，见 docs/04 第 1 节。
 * 注意：antd v4 采用 CSS-in-JS，运行时注入样式优先级高于静态样式，
 * 因此能用令牌表达的视觉一律在此覆盖，避免使用 !important。
 */
/* 主题对象整体以 any 声明：antd 各版本的组件令牌集合存在差异，
   使用宽松类型可避免因令牌键版本漂移导致的编译中断。 */
export const antdTheme: any = {
  token: {
    /* 主色系（品牌紫） */
    colorPrimary: '#6D5AE6',
    colorPrimaryHover: '#8B7BF0',
    colorPrimaryActive: '#5744C9',
    colorPrimaryBg: '#F0EDFF',
    colorPrimaryBgHover: '#E5E0FF',
    colorPrimaryBorder: '#C9BEFF',
    colorInfo: '#2E7CF6',
    colorSuccess: '#14A76C',
    colorWarning: '#E8890C',
    colorError: '#E5484D',
    colorLink: '#6D5AE6',
    colorLinkHover: '#8B7BF0',
    /* 文本 */
    colorTextBase: '#1D2129',
    colorText: '#1D2129',
    colorTextSecondary: '#4E5969',
    colorTextTertiary: '#86909C',
    colorTextQuaternary: '#A9B0BE',
    /* 背景 / 描边 */
    colorBgBase: '#FFFFFF',
    colorBgLayout: '#F4F5FA',
    colorBgContainer: '#FFFFFF',
    colorBgElevated: '#FFFFFF',
    colorFillAlter: '#EEF0F6',
    colorFillSecondary: '#EEF0F6',
    colorBorder: '#E8EAF1',
    colorBorderSecondary: '#EEF0F6',
    colorSplit: '#E8EAF1',
    /* 圆角 / 尺寸 / 字号 */
    borderRadius: 8,
    borderRadiusLG: 12,
    borderRadiusSM: 6,
    borderRadiusXS: 4,
    controlHeight: 34,
    controlHeightLG: 40,
    controlHeightSM: 28,
    fontSize: 14,
    fontFamily: '-apple-system, "Segoe UI", "Microsoft YaHei", system-ui, sans-serif',
    /* 阴影 */
    boxShadow: '0 1px 2px rgba(16,24,40,.06)',
    boxShadowSecondary: '0 4px 12px rgba(16,24,40,.08)',
    boxShadowTertiary: '0 1px 2px rgba(16,24,40,.06)',
    wireframe: false
  },
  components: {
    Layout: {
      headerBg: 'rgba(255, 255, 255, 0.86)',
      headerHeight: 56,
      headerPadding: '0 20px',
      bodyBg: '#F4F5FA',
      siderBg: '#17142E',
      triggerBg: '#17142E',
      triggerColor: '#A3A1C5'
    },
    Menu: {
      itemBg: 'transparent',
      subMenuItemBg: 'transparent',
      popupBg: '#FFFFFF',
      itemColor: '#4E5969',
      itemHoverBg: '#F7F8FC',
      itemHoverColor: '#1D2129',
      itemSelectedBg: '#F0EDFF',
      itemSelectedColor: '#6D5AE6',
      itemHeight: 38,
      itemMarginInline: 8,
      itemBorderRadius: 6,
      iconSize: 16,
      collapsedIconSize: 18
    },
    Table: {
      headerBg: '#FAFBFD',
      headerColor: '#4E5969',
      headerSplitColor: 'transparent',
      headerBorderRadius: 12,
      rowHoverBg: '#F7F6FE',
      borderColor: '#E8EAF1',
      cellPaddingBlock: 12,
      cellPaddingInline: 16,
      footerBg: '#FAFBFD'
    },
    Card: { borderRadiusLG: 12, paddingLG: 20, headerBg: 'transparent', headerFontSize: 16 },
    Button: { fontWeight: 500, primaryShadow: 'none', defaultShadow: 'none', dangerShadow: 'none' },
    Input: {
      activeShadow: '0 0 0 3px rgba(109,90,230,.28)',
      errorActiveShadow: '0 0 0 3px rgba(229,72,77,.22)'
    },
    Select: { optionSelectedBg: '#F0EDFF' },
    DatePicker: { activeShadow: '0 0 0 3px rgba(109,90,230,.28)' },
    Pagination: { itemActiveBg: '#6D5AE6', itemSize: 30 },
    Tabs: { itemSelectedColor: '#6D5AE6', inkBarColor: '#6D5AE6', titleFontSize: 14 },
    Tag: { defaultBg: '#EEF0F6', defaultColor: '#4E5969' },
    Modal: { borderRadiusLG: 12, titleFontSize: 16 },
    Drawer: { paddingLG: 24 },
    Descriptions: { labelBg: '#EEF0F6' },
    Statistic: { titleFontSize: 14, contentFontSize: 24 },
    Timeline: { tailColor: '#E8EAF1', dotBg: '#FFFFFF' },
    Form: { itemMarginBottom: 18, labelColor: '#4E5969' },
    Message: { contentBg: '#FFFFFF', colorText: '#1D2129' },
    Notification: { borderRadiusLG: 12 },
    Tree: { nodeSelectedBg: '#F0EDFF', nodeHoverBg: '#F5F6FA', titleHeight: 28 },
    Progress: { defaultColor: '#6D5AE6' },
    Switch: { colorPrimary: '#14A76C' },
    Alert: { borderRadiusLG: 8 },
    Breadcrumb: { itemColor: '#86909C', lastItemColor: '#1D2129', linkColor: '#4E5969' },
    Empty: { colorTextDescription: '#86909C' }
  }
}

export default antdTheme
