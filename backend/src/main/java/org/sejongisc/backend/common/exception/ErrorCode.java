package org.sejongisc.backend.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

  // GLOBAL

  INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버에 문제가 발생했습니다."),

  INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),

  ACCESS_DENIED(HttpStatus.FORBIDDEN, "해당 리소스에 접근할 권한이 없습니다."),

  RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 주소를 찾을 수 없습니다."),

  METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),

  UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 Content-Type입니다."),

  UPLOAD_SIZE_EXCEEDED(HttpStatus.PAYLOAD_TOO_LARGE, "업로드 크기 제한을 넘었습니다."),

  // PRICE DATA

  PRICE_DATA_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 주식의 가격 데이터가 존재하지 않습니다."),

  // BACKTEST

  INVALID_BACKTEST_JSON_PARAMS(HttpStatus.BAD_REQUEST, "유효하지 않은 paramsJson 요청값 입니다."),

  INVALID_BACKTEST_PARAMS(HttpStatus.BAD_REQUEST, "유효하지 않은 백테스트 파라미터입니다."),

  BACKTEST_INDICATOR_NOT_FOUND(HttpStatus.BAD_REQUEST, "지원하지 않는 보조지표입니다."),

  BACKTEST_OPERAND_INVALID(HttpStatus.BAD_REQUEST, "전략 피연산자(Operand) 설정이 올바르지 않습니다."),

  BACKTEST_EXECUTION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백테스트 실행 중 오류가 발생했습니다."),

  BACKTEST_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 백테스트가 존재하지 않습니다."),

  BACKTEST_OWNER_MISMATCH(HttpStatus.FORBIDDEN, "백테스트 소유자가 아닙니다."),

  BACKTEST_TEMPLATE_MISMATCH(HttpStatus.BAD_REQUEST, "백테스트 템플릿이 일치하지 않습니다."),

  BACKTEST_METRICS_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 백테스트 결과 정보가 존재하지 않습니다."),



  // TEMPLATE

  TEMPLATE_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 템플릿이 존재하지 않습니다."),

  TEMPLATE_OWNER_MISMATCH(HttpStatus.FORBIDDEN, "템플릿 소유자가 아닙니다."),

  // POINT

  INVALID_PERIOD(HttpStatus.BAD_REQUEST, "유효하지 않은 리더보드 기간입니다."),

  INVALID_POINT_AMOUNT(HttpStatus.BAD_REQUEST, "포인트 변동량은 0일 수 없습니다"),

  NOT_ENOUGH_POINT_BALANCE(HttpStatus.BAD_REQUEST, "포인트 잔액이 부족합니다"),

  CONCURRENT_UPDATE(HttpStatus.CONFLICT, "동시성 업데이트에 실패했습니다. 다시 시도해주세요."),

  ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 포인트 계정을 찾을 수 없습니다."),

  ACCOUNT_REQUIRED(HttpStatus.BAD_REQUEST, "계정 정보는 필수입니다."),

  POINT_TRANSACTION_TOTAL_MISMATCH(HttpStatus.BAD_REQUEST, "포인트 거래 내역의 합계가 0이 아닙니다."),

  // AUTH

  UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증에 실패했습니다."),

  MISSING_AUTH_TOKEN(HttpStatus.UNAUTHORIZED, "인증 토큰이 필요합니다."),

  MISSING_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 필요합니다."),

  INVALID_ACCESS_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 엑세스 토큰입니다."),

  // EMAIL
  EMAIL_CODE_NOT_FOUND(HttpStatus.NOT_FOUND, "이메일 인증 코드를 찾을 수 없습니다"),

  EMAIL_CODE_MISMATCH(HttpStatus.BAD_REQUEST, "인증 코드가 일치하지 않습니다."),

  EMAIL_INVALID_EMAIL(HttpStatus.BAD_REQUEST, "유효하지 않은 이메일입니다."),

  EMAIL_ALREADY_VERIFIED(HttpStatus.BAD_REQUEST, "24시간 이내에 이미 인증된 이메일입니다."),

  RESET_CODE_EXPIRED(HttpStatus.BAD_REQUEST, "비밀번호 재설정 코드가 만료되었습니다."),

  INVALID_RESET_CODE(HttpStatus.BAD_REQUEST, "유효하지 않은 비밀번호 재설정 코드입니다."),

  // QUANTBOT
  EXECUTION_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 퀀트봇 실행 내역이 존재하지 않습니다."),

  XAI_REPORT_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 XAI 리포트가 존재하지 않습니다."),

  // ASSET MANAGEMENT / KIWOOM

  ASSET_MANAGEMENT_ACCOUNT_FORBIDDEN(HttpStatus.FORBIDDEN, "자산운용팀 계좌 조회 권한이 없습니다."),

  INVALID_KIWOOM_EXCHANGE_TYPE(HttpStatus.BAD_REQUEST, "지원하지 않는 국내거래소구분입니다. KRX 또는 NXT만 사용할 수 있습니다."),

  INVALID_KIWOOM_QUERY_DATE(HttpStatus.BAD_REQUEST, "조회일은 yyyyMMdd 형식이어야 합니다."),

  KIWOOM_AUTH_FAILED(HttpStatus.BAD_GATEWAY, "키움증권 인증에 실패했습니다."),

  KIWOOM_API_FAILED(HttpStatus.BAD_GATEWAY, "키움증권 계좌 조회 중 오류가 발생했습니다."),

  KIWOOM_EMPTY_RESPONSE(HttpStatus.BAD_GATEWAY, "키움증권 계좌 조회 응답이 비어 있습니다."),

  KIWOOM_PAGING_LIMIT_EXCEEDED(HttpStatus.BAD_GATEWAY, "키움증권 계좌 조회 페이지 처리 한도를 초과했습니다."),

  INVALID_KIWOOM_US_EXCHANGE_TYPE(HttpStatus.BAD_REQUEST, "지원하지 않는 미국거래소구분입니다. AMEX, NASDAQ, NYSE만 사용할 수 있습니다."),

  INVALID_KIWOOM_STOCK_CODE(HttpStatus.BAD_REQUEST, "종목코드는 비어 있을 수 없습니다."),

  INVALID_KIWOOM_MARKET_TYPE(HttpStatus.BAD_REQUEST, "시장구분은 비어 있을 수 없습니다."),

  KIWOOM_CHART_API_FAILED(HttpStatus.BAD_GATEWAY, "키움증권 차트 조회 중 오류가 발생했습니다."),

  KIWOOM_CHART_MALFORMED_RESPONSE(HttpStatus.BAD_GATEWAY, "키움증권 차트 응답 형식이 올바르지 않습니다."),

  // COMPETITION

  COMPETITION_ALREADY_OPEN(HttpStatus.CONFLICT, "시작 전이거나 진행 중인 대회가 이미 있습니다."),

  INVALID_COMPETITION_PERIOD(HttpStatus.BAD_REQUEST, "대회 종료일은 시작일보다 늦어야 합니다."),

  COMPETITION_START_DATE_PAST(HttpStatus.BAD_REQUEST, "대회 시작일은 오늘 이후여야 합니다."),

  COMPETITION_NO_PARTICIPANTS(HttpStatus.BAD_REQUEST, "참가할 활동 회원이 없습니다."),

  COMPETITION_TEAM_UNASSIGNED(HttpStatus.BAD_REQUEST, "팀이 배정되지 않은 활동 회원이 있습니다. 회원 관리에서 팀을 배정해 주세요."),

  COMPETITION_NOT_FOUND(HttpStatus.NOT_FOUND, "대회를 찾을 수 없습니다."),

  COMPETITION_STOCK_NOT_FOUND(HttpStatus.NOT_FOUND, "거래 대상 종목을 찾을 수 없습니다."),

  COMPETITION_PARTICIPANT_NOT_FOUND(HttpStatus.NOT_FOUND, "대회 참가 정보를 찾을 수 없습니다."),

  INVALID_COMPETITION_MARKET(HttpStatus.BAD_REQUEST, "지원하지 않는 시장 구분입니다. KR 또는 US만 사용할 수 있습니다."),

  COMPETITION_INSUFFICIENT_CASH(HttpStatus.BAD_REQUEST, "현금이 부족합니다."),

  COMPETITION_INSUFFICIENT_HOLDING(HttpStatus.BAD_REQUEST, "보유 수량이 부족합니다."),

  COMPETITION_NOT_ACTIVE(HttpStatus.BAD_REQUEST, "진행 중인 대회가 아닙니다."),

  COMPETITION_NOT_ENDED(HttpStatus.CONFLICT, "종료되어 결과 확인을 기다리는 대회만 결과를 공개할 수 있습니다."),

  COMPETITION_PARTICIPANT_EXCLUDED(HttpStatus.FORBIDDEN, "대회에서 제외되어 거래할 수 없습니다."),

  COMPETITION_MARKET_NOT_SUPPORTED(HttpStatus.BAD_REQUEST, "국내 종목만 거래할 수 있습니다."),

  COMPETITION_ORDER_CLOSED(HttpStatus.BAD_REQUEST, "주문 가능 시간이 아닙니다."),

  COMPETITION_PRICE_UNAVAILABLE(HttpStatus.BAD_REQUEST, "오늘 종가가 아직 없어 주문할 수 없습니다."),

  PRICE_CHANGED(HttpStatus.CONFLICT, "종가가 바뀌었습니다. 새 종가를 확인한 뒤 다시 주문해 주세요."),

  COMPETITION_IDEMPOTENCY_KEY_REUSED(HttpStatus.CONFLICT, "같은 주문 키로 다른 주문이 이미 접수되었습니다."),

  COMPETITION_ORDER_CONFLICT(HttpStatus.CONFLICT, "동시에 처리 중인 주문이 있습니다. 잠시 후 다시 시도해 주세요."),

  COMPETITION_INSUFFICIENT_DEPOSIT(HttpStatus.BAD_REQUEST, "예금이 부족합니다."),

  COMPETITION_TRANSFER_CLOSED(HttpStatus.BAD_REQUEST, "입출금 가능 시간이 아닙니다."),

  COMPETITION_TRANSFER_CONFLICT(HttpStatus.CONFLICT, "같은 계좌의 다른 요청과 겹쳤습니다. 잠시 후 다시 시도해 주세요."),

  COMPETITION_RESULT_NOT_PUBLIC(HttpStatus.FORBIDDEN, "결과 발표 전에는 순위를 볼 수 없습니다."),

  // USER

  USER_NOT_FOUND(HttpStatus.NOT_FOUND, "유저를 찾을 수 없습니다."),

  DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),

  DUPLICATE_PHONE(HttpStatus.CONFLICT, "이미 사용 중인 전화번호입니다."),

  DUPLICATE_USER(HttpStatus.CONFLICT, "이미 가입된 사용자입니다."),

  INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),

  FEEDBACK_CONTENT_REQUIRED(HttpStatus.BAD_REQUEST, "피드백 내용은 필수입니다."),

  USER_WITHDRAWN(HttpStatus.FORBIDDEN, "탈퇴한 회원은 로그인할 수 없습니다."),

  NEED_PENDING_APPROVAL(HttpStatus.FORBIDDEN, "가입 승인 대기 중입니다. 관리자의 확인 후 이용 가능합니다"),

  NOT_MANAGER_POSITION(HttpStatus.FORBIDDEN, "관리자 포지션만 가능한 기능입니다. (팀장, 부회장, 회장)"),

  // EXCEL

  INVALID_FILE_FORMAT(HttpStatus.BAD_REQUEST, "지원하지 않는 파일 형식입니다. .xlsx 파일을 업로드해주세요."),

  INVALID_EXCEL_STRUCTURE(HttpStatus.UNPROCESSABLE_ENTITY, "엑셀 양식이 일치하지 않습니다. 필수 컬럼을 확인해주세요."),

  EMPTY_FILE(HttpStatus.BAD_REQUEST, "업로드된 파일이 비어있습니다."),

  // BETTING

  STOCK_NOT_FOUND(HttpStatus.NOT_FOUND, "주식 종목이 존재하지 않습니다."),

  BET_ROUND_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 라운드입니다."),

  BET_DUPLICATE(HttpStatus.CONFLICT, "이미 이 라운드에 베팅했습니다."),

  BET_ROUND_CLOSED(HttpStatus.CONFLICT, "베팅 가능 시간이 아닙니다."),

  BET_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 베팅을 찾을 수 없습니다."),

  BET_POINT_TOO_LOW(HttpStatus.CONFLICT, "베팅 포인트는 10 이상이어야 합니다."),

  BET_ROUND_NOT_CLOSED(HttpStatus.CONFLICT, "닫히지 않은 배팅입니다."),

  BET_ALREADY_PROCESSED(HttpStatus.CONFLICT, "이미 취소되었거나 처리된 베팅입니다."),

  // BOARD

  POST_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 게시물을 찾을 수 없습니다."),

  INVALID_POST_OWNER(HttpStatus.FORBIDDEN, "게시물 수정/삭제 권한이 없습니다."),

  COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 댓글을 찾을 수 없습니다."),

  INVALID_COMMENT_OWNER(HttpStatus.FORBIDDEN, "댓글 수정/삭제 권한이 없습니다."),

  INVALID_PARENT_COMMENT(HttpStatus.BAD_REQUEST, "부모 댓글이 해당 게시판에 속해 있지 않습니다."),

  ALREADY_CHILD_COMMENT(HttpStatus.BAD_REQUEST, "대댓글에는 다시 대댓글을 작성할 수 없습니다."),

  BOARD_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 게시판을 찾을 수 없습니다."),

  INVALID_BOARD_TYPE(HttpStatus.BAD_REQUEST, "상위 게시판에는 글을 작성할 수 없습니다."),

  INVALID_POST_CONTENT(HttpStatus.BAD_REQUEST, "게시물 본문 형식이 올바르지 않습니다."),

  INVALID_UPLOAD_FILE(HttpStatus.BAD_REQUEST, "업로드할 수 없는 파일입니다."),

  UNSUPPORTED_IMAGE_TYPE(HttpStatus.BAD_REQUEST, "지원하지 않는 이미지 형식입니다."),

  POST_MEDIA_NOT_FOUND(HttpStatus.NOT_FOUND, "업로드된 게시물 파일을 찾을 수 없습니다."),

  PUBLIC_PAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "공개 페이지를 찾을 수 없습니다."),

  DUPLICATE_BOARD_NAME(HttpStatus.CONFLICT, "이미 존재하는 게시판 이름입니다."),

  RESERVED_BOARD_NAME(HttpStatus.BAD_REQUEST, "사용할 수 없는 게시판 이름입니다."),

  PROTECTED_BOARD(HttpStatus.BAD_REQUEST, "수정하거나 삭제할 수 없는 게시판입니다."),

  POST_NOT_ARCHIVED(HttpStatus.BAD_REQUEST, "아카이브에 보관된 게시물이 아닙니다."),

  RESTORE_TARGET_BOARD_NOT_FOUND(HttpStatus.NOT_FOUND, "복원할 동일한 이름의 하위 게시판을 먼저 생성해주세요."),

  // ATTENDANCE

  SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 출석 세션이 존재하지 않습니다."),

  ROUND_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 출석 라운드가 존재하지 않습니다."),

  ROUND_NOT_ACTIVE(HttpStatus.FORBIDDEN, "출석 라운드가 진행 중이 아닙니다."),

  ROUND_DATE_REQUIRED(HttpStatus.BAD_REQUEST, "출석 라운드 날짜가 필요합니다."),

  START_AT_REQUIRED(HttpStatus.BAD_REQUEST, "출석 라운드 시작 시간이 필요합니다."),

  ROUND_NAME_REQUIRED(HttpStatus.BAD_REQUEST, "출석 라운드 이름이 필요합니다."),

  STATUS_REQUIRED(HttpStatus.BAD_REQUEST, "출석 상태가 필요합니다."),

  DEVICE_ID_REQUIRED(HttpStatus.BAD_REQUEST, "출석 체크를 위한 기기 ID가 필요합니다."),

  END_AT_MUST_BE_AFTER_START_AT(HttpStatus.BAD_REQUEST, "출석 라운드 종료 시간은 시작 시간 이후여야 합니다."),

  QR_TOKEN_MALFORMED(HttpStatus.BAD_REQUEST, "QR 토큰 형식이 올바르지 않습니다."),

  ALREADY_CHECKED_IN(HttpStatus.FORBIDDEN, "이미 출석 체크되었습니다."),

  INVALID_ATTENDANCE_STATUS(HttpStatus.BAD_REQUEST, "유효하지 않은 출석 상태입니다."),

  DEVICE_ALREADY_USED(HttpStatus.FORBIDDEN, "해당 기기는 이미 출석 체크에 사용되었습니다."),

  ALREADY_JOINED(HttpStatus.FORBIDDEN, "이미 출석 세션에 참여 중입니다."),

  NOT_SESSION_MEMBER(HttpStatus.FORBIDDEN, "출석 세션의 멤버가 아닙니다."),

  TARGET_NOT_SESSION_MEMBER(HttpStatus.BAD_REQUEST, "대상 사용자가 출석 세션의 멤버가 아닙니다."),

  CANNOT_MODIFY_OWNER(HttpStatus.BAD_REQUEST, "출석 세션 소유자는 변경하거나 제거할 수 없습니다."),

  UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "인증되지 않은 사용자입니다."),

  NOT_SESSION_ADMIN(HttpStatus.FORBIDDEN, "세션 관리자 권한이 없습니다."),

  NOT_SESSION_OWNER(HttpStatus.FORBIDDEN, "세션 소유자 권한이 없습니다.");

  private final HttpStatus status;
  private final String message;

  ErrorCode(HttpStatus status, String message) {
    this.status = status;
    this.message = message;
  }
}
