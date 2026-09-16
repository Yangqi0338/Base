ALTER TABLE
  `order_state_record` MODIFY COLUMN `before_order_state` int NULL COMMENT '变更前订单状态[0新订单,1C端待付款,2渠道商待付款,4派发中,6待发货,8待收货,10已收货,12已完成,14售后中,99已关闭]',
  MODIFY COLUMN `after_order_state` int NULL COMMENT '变更后订单状态[0新订单,1C端待付款,2渠道商待付款,4派发中,6待发货,8待收货,10已收货,12已完成,14售后中,99已关闭]';
