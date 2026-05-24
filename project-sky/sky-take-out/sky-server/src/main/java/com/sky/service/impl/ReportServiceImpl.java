package com.sky.service.impl;

import com.sky.dto.GoodsSalesDTO;
import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.UserMapper;
import com.sky.service.ReportService;
import com.sky.service.WorkspaceService;
import com.sky.vo.*;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.util.StringUtil;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportServiceImpl implements ReportService {
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WorkspaceService workspaceService;

    @Override
    public TurnoverReportVO getTurnoverStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList = new ArrayList<>();
        dateList.add(begin);
        List<Double> turnoverList = new ArrayList<>();
        while (begin.isBefore(end.plusDays(1))) {
            Map map = new HashMap();
            map.put("begin", LocalDateTime.of(begin, LocalDateTime.MIN.toLocalTime()));
            map.put("end", LocalDateTime.of(begin, LocalDateTime.MAX.toLocalTime()));
            map.put("status", Orders.COMPLETED); // 订单状态：已完成
            begin = begin.plusDays(1);
            dateList.add(begin);
            Double turnover = orderMapper.sumByMap(map);
            turnover = turnover == null? 0.0 : turnover;
            turnoverList.add(turnover);
        }
        dateList.remove(dateList.size() - 1);

        TurnoverReportVO turnoverReportVO = new TurnoverReportVO();
        turnoverReportVO.setDateList(StringUtils.join(dateList, ","));
        turnoverReportVO.setTurnoverList(StringUtils.join(turnoverList, ","));

        return turnoverReportVO;
    }

    @Override
    public UserReportVO getUserStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList = new ArrayList<>();
        dateList.add(begin);
        List<Integer> totalList = new ArrayList<>();
        List<Integer> newList = new ArrayList<>();
        while (begin.isBefore(end.plusDays(1))) {
            Map map = new HashMap();
            map.put("end", LocalDateTime.of(begin, LocalDateTime.MAX.toLocalTime()));
            Integer total = userMapper.countByMap(map) == null? 0 : userMapper.countByMap(map);
            totalList.add(total);

            map.put("begin", LocalDateTime.of(begin, LocalDateTime.MIN.toLocalTime()));
            Integer newcus = userMapper.countByMap(map) == null? 0 : userMapper.countByMap(map);
            newList.add(newcus);

            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        dateList.remove(dateList.size() - 1);

        return UserReportVO.builder()
                .dateList(StringUtils.join(dateList, ","))
                .totalUserList(StringUtils.join(totalList, ","))
                .newUserList(StringUtils.join(newList, ","))
                .build();
    }

    @Override
    public OrderReportVO getOrdersStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList = new ArrayList<>();
        dateList.add(begin);
        Map map1 = new HashMap();
        List<Integer> ordersList = new ArrayList<>();
        Integer totalorders = orderMapper.countOrdersStatistics(map1);
        List<Integer> validordersList = new ArrayList<>();
        map1.put("status", Orders.COMPLETED);
        Integer validorders = orderMapper.countOrdersStatistics(map1);

        while (begin.isBefore(end.plusDays(1))) {
            Map map = new HashMap();
            map.put("end", LocalDateTime.of(begin, LocalDateTime.MAX.toLocalTime()));
            map.put("begin", LocalDateTime.of(begin, LocalDateTime.MIN.toLocalTime()));
            Integer orders = orderMapper.countOrdersStatistics(map) == null? 0 : orderMapper.countOrdersStatistics(map);
            ordersList.add(orders);
            map.put("status", Orders.COMPLETED);
            Integer validorder = orderMapper.countOrdersStatistics(map) == null? 0 : orderMapper.countOrdersStatistics(map);
            validordersList.add(validorder);

            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        dateList.remove(dateList.size() - 1);

        return OrderReportVO.builder()
                .dateList(StringUtils.join(dateList, ","))
                .orderCountList(StringUtils.join(ordersList, ","))
                .validOrderCountList(StringUtils.join(validordersList, ","))
                .totalOrderCount(totalorders)
                .validOrderCount(validorders)
                // double类型的百分比，保留两位小数
                .orderCompletionRate(validorders * 1.0 / totalorders)
                .build();

    }

    @Override
    public SalesTop10ReportVO getTop10(LocalDate begin, LocalDate end) {
        List<String> nameList = new ArrayList<>();
        List<Integer> countList = new ArrayList<>();
        List<GoodsSalesDTO> goodsSalesDTO = orderMapper.gesSalesTop10(LocalDateTime.of(begin, LocalDateTime.MIN.toLocalTime()), LocalDateTime.of(end, LocalDateTime.MAX.toLocalTime()));
        for (GoodsSalesDTO dto : goodsSalesDTO) {
            nameList.add(dto.getName());
            countList.add(dto.getNumber());
        }
        return SalesTop10ReportVO.builder()
                .nameList(StringUtils.join(nameList, ","))
                .numberList(StringUtils.join(countList, ","))
                .build();
    }

    @Override
    public void exportBusinessData(HttpServletResponse response) {
        LocalDate datebegin = LocalDate.now().minusDays(30);
        LocalDate dateend = LocalDate.now().minusDays(1);

        BusinessDataVO businessData = workspaceService.getBusinessData(LocalDateTime.of(datebegin, LocalDateTime.MIN.toLocalTime()), LocalDateTime.of(dateend, LocalDateTime.MAX.toLocalTime()));

        InputStream in = this.getClass().getClassLoader().getResourceAsStream("template/运营数据报表模板.xlsx");

        try {
            XSSFWorkbook excel = new XSSFWorkbook(in);
            XSSFSheet sheet = excel.getSheetAt(0);

            sheet.getRow(1).getCell(1).setCellValue("时间" + datebegin + "至" + dateend);
            sheet.getRow(3).getCell(2).setCellValue(businessData.getTurnover());
            sheet.getRow(3).getCell(4).setCellValue(businessData.getOrderCompletionRate());
            sheet.getRow(3).getCell(6).setCellValue(businessData.getNewUsers());

            sheet.getRow(4).getCell(2).setCellValue(businessData.getValidOrderCount());
            sheet.getRow(4).getCell(4).setCellValue(businessData.getUnitPrice());

            for (int i = 0; i < 30; i++) {
                LocalDate date = datebegin.plusDays(i);
                BusinessDataVO data = workspaceService.getBusinessData(LocalDateTime.of(date, LocalDateTime.MIN.toLocalTime()), LocalDateTime.of(date, LocalDateTime.MAX.toLocalTime()));
                sheet.getRow(7 + i).getCell(1).setCellValue(date.toString());
                sheet.getRow(7 + i).getCell(2).setCellValue(data.getTurnover());
                sheet.getRow(7 + i).getCell(3).setCellValue(data.getValidOrderCount());
                sheet.getRow(7 + i).getCell(4).setCellValue(data.getOrderCompletionRate());
                sheet.getRow(7 + i).getCell(5).setCellValue(data.getUnitPrice());
                sheet.getRow(7 + i).getCell(6).setCellValue(data.getNewUsers());
            }

            ServletOutputStream outputStream = response.getOutputStream();
            excel.write(outputStream);
            outputStream.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
