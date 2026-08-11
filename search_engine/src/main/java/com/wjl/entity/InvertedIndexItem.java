package com.wjl.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InvertedIndexItem {
    private Integer weight; //权重
    private Integer offe; //起始位置
}
