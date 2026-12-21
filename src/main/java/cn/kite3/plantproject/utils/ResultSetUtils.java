package cn.kite3.plantproject.utils;

import com.google.common.base.CaseFormat;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class ResultSetUtils {

    public static <T> List<T> resultSetToBean(ResultSet resultSet, Class<T> beanClass) {
        // 获取Bean对象内的所有属性
        try {
            Field[] fields = beanClass.getDeclaredFields();
            List<T> beanList = new ArrayList<>();
            if (resultSet != null) {
                while (resultSet.next()) {
                    // 每当有一行数据就创建一个Bean对象
                    T object = (T) beanClass.newInstance();
                    ResultSetMetaData rsMeta=resultSet.getMetaData();
                    int columnCount=rsMeta.getColumnCount();
                    for (int i=1; i<=columnCount; i++) {
                        String columnName = rsMeta.getColumnLabel(i);
                        String fieldName = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, columnName); //下划线转驼峰
                        Field field = null;
                        for (Field f : fields) {
                            if(fieldName.equals(f.getName())) {field = f;break;}
                        }
                        if(field == null) continue;
                        Method setField = beanClass.getMethod("set" + fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1), field.getType());
                        if( field.getType().isAssignableFrom(Date.class)){
                            setField.invoke(object, resultSet.getDate(columnName));
                        }
                        else if( field.getType().isAssignableFrom(Long.class)){
                            setField.invoke(object, resultSet.getLong(columnName));
                        }
                        else if( field.getType().isAssignableFrom(Integer.class)){
                            setField.invoke(object, resultSet.getInt(columnName));
                        }
                        else if( field.getType().isAssignableFrom(String.class)){
                            setField.invoke(object, resultSet.getString(columnName));
                        }
                        else if( field.getType().isAssignableFrom(Double.class)){
                            setField.invoke(object, resultSet.getDouble(columnName));
                        }else{
                            setField.invoke(object, resultSet.getObject(columnName));
                        }
                    }
                    beanList.add(object);
                }
            }
            return beanList;
        }catch (Exception e){
            throw new RuntimeException(e);
        }
    }


    public static List resultSetToList(ResultSet rs) throws java.sql.SQLException{
        if(rs==null){
            return null;
        }

        ResultSetMetaData md = rs.getMetaData();
        int columnCount = md.getColumnCount();

        List list = new ArrayList();
        Map rowData;
        while (rs.next()){
            rowData = new HashMap(columnCount);
            for (int i=1; i<=columnCount; i++){

                rowData.put(md.getColumnName(i),rs.getObject(i));


            }
            list.add(rowData);
        }
        return list;
    }

    /**
     *
     * @param bean 需要封装的vo
     * @param map 需要转换的map
     * @return 已经封装好数据的vo（object）
     */
    public static  Object mapToBean(Object bean, Map map) {
        Map methods = new HashMap();
        Method m[] = bean.getClass().getMethods();
        for (int i = 0; i < m.length; i++) {
            Method method = m[i];
            String methodName = method.getName().toUpperCase();
            methods.put(methodName, method);
        }

        Iterator it = null;
        String key = "";
        it = map.keySet().iterator();
        while (it.hasNext()) {
            key = (String) it.next();
            String name = "GET" + key.toUpperCase();
            if (methods.containsKey(name)) {
                Method setMethod = (Method) methods.get("SET" + key.toUpperCase());
                try {
                    if(setMethod!=null){
                        Object[] obj=null;
                        obj=new Object[1];
                        obj[0]=map.get(key);
                        setMethod.invoke(bean, obj);
                    }
                    else{
                        continue;
                    }
                } catch (IllegalAccessException e) {
                    e.printStackTrace();
                } catch (InvocationTargetException e) {
                    e.printStackTrace();
                }

            }
        }
        return bean;
    }

}
