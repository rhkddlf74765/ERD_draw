def dms_to_decimal(degrees, minutes, seconds, direction='N'):
    """
    도, 분, 초를 십진수 도(Decimal Degrees)로 변환합니다.
    """
    # 공식: Degree + (Minute/60) + (Second/3600)
    decimal = float(degrees) + (float(minutes) / 60) + (float(seconds) / 3600)
    
    # 남위(S)나 서경(W)인 경우 음수로 처리 (한국은 북위, 동경이라 양수임)
    if direction in ['S', 'W']:
        decimal = -decimal
        
    # AR 내비게이션 정밀도를 위해 소수점 6자리까지 반올림
    return round(decimal, 6)

# 1. 수집한 데이터 변환 테스트
lat_d, lat_m, lat_s = 37, 33, 19
lon_d, lon_m, lon_s = 127, 2, 39

latitude = dms_to_decimal(lat_d, lat_m, lat_s)
longitude = dms_to_decimal(lon_d, lon_m, lon_s)

print(f"--- 변환 결과 ---")
print(f"위도(Lat): {latitude}")
print(f"경도(Lon): {longitude}")

# 2. PostGIS 입력용 SQL 구문 자동 생성 예시
print(f"\n--- PostGIS SQL ---")
print(f"ST_GeomFromText('POINT({longitude} {latitude})', 4326)")
