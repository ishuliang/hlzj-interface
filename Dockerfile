FROM docker.m.daocloud.io/openjdk:8-jdk-slim
# 复制生成的 jar 文件到容器中
COPY  ./target/*.jar /app/hems-interface-0.0.1-SNAPSHOT.jar
# 设置工作目录
WORKDIR /app
# 暴露端口
EXPOSE 10004
# 设置时区为 Asia/Shanghai
ENV TZ=Asia/Shanghai

#RUN apt-get update
# 设置容器的时区
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

#设置变量，变量名不能用-，比如不能用user-name，可以用userName
ENV DB_USER_NAME="sa"
ENV DB_PASSWORD="helian@2024"
#ENV DB_URL="172.18.4.11"
ENV PROFILE="beijing301"
ENV DATABASE_NAME="hems_integrate"

# 定义启动命令
ENTRYPOINT ["sh","-c","java -jar hems-interface-0.0.1-SNAPSHOT.jar --spring.profiles.active=$PROFILE --spring.datasource.username=$DB_USER_NAME --spring.datasource.url=$DB_URL:1433;DatabaseName=$DATABASE_NAME --spring.datasource.password=$DB_PASSWORD"]