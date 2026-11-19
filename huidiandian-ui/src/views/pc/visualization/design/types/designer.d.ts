export interface ComponentStyle {
  'text-align'?: string
  gap?: number
  'z-index'?: number
  'background-color'?: string
  'box-shadow'?: string
  'border-radius'?: string
  color?: string
  fontSize?: string
  padding?: string
  margin?: string
  [key: string]: any
}

export interface ShowCondition {
  field: string
  op: 'eq' | 'ne' | 'gt' | 'lt' | 'contains'
  value: any
}

export interface ShowConfig {
  show: boolean
  condition: 'and' | 'or'
  configs: ShowCondition[]
}

export interface TabItem {
  label: string
  name: string
  bodyHeight?: number
  children: ComponentItem[]
}

export interface ComponentItem {
  id: string
  i: string // 唯一标识
  nameDisplay: string
  displayType: string
  category?: string
  x: number
  y: number
  w: number
  h: number
  minW?: number
  minH?: number
  columnName?: string
  label?: string
  defaultValue?: any
  placeholder?: string
  span?: number
  required?: number
  disabled?: number
  readonly?: number
  formCol?: boolean
  showTitle?: boolean
  style?: ComponentStyle
  props?: Record<string, any>
  config?: Record<string, any>
  showConfig?: ShowConfig
  children?: ComponentItem[]
  tabs?: TabItem[]
  activeTab?: string
  optionsArray?: Array<{ label: string; value: any; color?: string }>
}

export interface FormConf {
  formRef?: string
  formModel?: string
  size?: 'large' | 'default' | 'small'
  labelPosition?: 'right' | 'left' | 'top'
  labelWidth?: number
  gutter?: number
  bgColor?: string
  borderRadius?: number
  pageStyle?: string
  onloadJs?: string
  beforeSubmitJs?: string
  afterSubmitJs?: string
  tableName?: string
  [key: string]: any
}

export interface VisualizationTemplateData {
  id?: string
  templateId?: string
  moduleId?: string
  name: string
  isPc: number
  isTemplate: number
  pageName?: string
  showType: number
  configs?: string
  result?: {
    html: ComponentItem[]
    form: FormConf
    dynamicsComponentList?: any[]
  }
}
