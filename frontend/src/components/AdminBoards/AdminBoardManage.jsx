import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  Check,
  CornerDownRight,
  Folder,
  Pencil,
  Plus,
  RefreshCw,
  ShieldCheck,
  Trash2,
  X,
} from 'lucide-react';
import { toast } from 'react-toastify';
import {
  createBoard,
  deleteBoard,
  getParentBoards,
  getSubBoards,
  renameBoard,
} from '../../utils/boardApi';
import { isAllBoardName, toBoardRouteSegment } from '../../utils/boardRoute';
import styles from './AdminBoardManage.module.css';

const RESERVED_TOP_LEVEL_SEGMENTS = new Set([
  'root',
  'disclosure',
  'disclosures',
  'write',
]);

const AdminBoardManage = () => {
  const [parentBoards, setParentBoards] = useState([]);
  const [subBoards, setSubBoards] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [newParentName, setNewParentName] = useState('');
  const [addingChildParentId, setAddingChildParentId] = useState(null);
  const [newChildName, setNewChildName] = useState('');

  const [editingBoardId, setEditingBoardId] = useState(null);
  const [editingBoardName, setEditingBoardName] = useState('');
  const latestRequestIdRef = useRef(0);

  const loadBoards = useCallback(async ({ showError = true } = {}) => {
    const requestId = ++latestRequestIdRef.current;
    setLoading(true);
    setLoadError('');
    try {
      const [parentsData, childrenData] = await Promise.all([
        getParentBoards(),
        getSubBoards(),
      ]);
      if (requestId !== latestRequestIdRef.current) return;
      setParentBoards(Array.isArray(parentsData) ? parentsData : []);
      setSubBoards(Array.isArray(childrenData) ? childrenData : []);
    } catch (err) {
      if (requestId !== latestRequestIdRef.current) return;
      const message = err?.message || '게시판 목록을 불러오지 못했습니다.';
      setLoadError(message);
      if (showError) {
        toast.error(message);
      }
    } finally {
      if (requestId === latestRequestIdRef.current) {
        setLoading(false);
      }
    }
  }, []);

  useEffect(() => {
    loadBoards();
    return () => {
      latestRequestIdRef.current += 1;
    };
  }, [loadBoards]);

  const sortedParents = useMemo(() => {
    return [...parentBoards].sort((a, b) => {
      const aIsAll = isAllBoardName(a.boardName) ? 0 : 1;
      const bIsAll = isAllBoardName(b.boardName) ? 0 : 1;
      return aIsAll - bIsAll;
    });
  }, [parentBoards]);

  const childrenByParentId = useMemo(() => {
    const grouped = new Map();
    for (const child of subBoards) {
      const key = child.parentBoardId;
      if (!grouped.has(key)) {
        grouped.set(key, []);
      }
      grouped.get(key).push(child);
    }
    return grouped;
  }, [subBoards]);

  const startEdit = (board) => {
    setAddingChildParentId(null);
    setNewChildName('');
    setEditingBoardId(board.boardId);
    setEditingBoardName(board.boardName || '');
  };

  const cancelEdit = () => {
    setEditingBoardId(null);
    setEditingBoardName('');
  };

  const startAddChild = (parentId) => {
    cancelEdit();
    setAddingChildParentId(parentId);
    setNewChildName('');
  };

  const cancelAddChild = () => {
    setAddingChildParentId(null);
    setNewChildName('');
  };

  const validateTopLevelBoardName = (rawName, excludeBoardId = null) => {
    const segment = toBoardRouteSegment(rawName);
    if (!segment || RESERVED_TOP_LEVEL_SEGMENTS.has(segment)) {
      return '사용할 수 없는 게시판 이름입니다.';
    }
    if (
      parentBoards.some(
        (b) =>
          b.boardId !== excludeBoardId &&
          toBoardRouteSegment(b.boardName) === segment
      )
    ) {
      return '이미 같은 경로를 사용하는 최상위 게시판이 있습니다.';
    }
    return null;
  };

  const handleCreateParent = async (e) => {
    e.preventDefault();
    if (submitting) return;

    const trimmed = newParentName.trim();
    if (!trimmed) {
      toast.error('팀 게시판 이름을 입력해주세요.');
      return;
    }

    const validationError = validateTopLevelBoardName(trimmed);
    if (validationError) {
      toast.error(validationError);
      return;
    }

    setSubmitting(true);
    try {
      await createBoard(trimmed, null);
      toast.success(`'${trimmed}' 팀 게시판이 추가되었습니다.`);
      setNewParentName('');
      await loadBoards();
    } catch (err) {
      toast.error(err?.message || '팀 게시판 추가에 실패했습니다.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleCreateChild = async (parentId) => {
    if (submitting) return;

    const trimmed = newChildName.trim();
    if (!trimmed) {
      toast.error('하위 게시판 이름을 입력해주세요.');
      return;
    }

    setSubmitting(true);
    try {
      await createBoard(trimmed, parentId);
      toast.success(`'${trimmed}' 하위 게시판이 추가되었습니다.`);
      cancelAddChild();
      await loadBoards();
    } catch (err) {
      toast.error(err?.message || '하위 게시판 추가에 실패했습니다.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRename = async (board) => {
    if (submitting) return;

    const trimmed = editingBoardName.trim();
    if (!trimmed) {
      toast.error('게시판 이름을 입력해주세요.');
      return;
    }

    if (trimmed === String(board.boardName || '').trim()) {
      cancelEdit();
      return;
    }

    if (!board.parentBoardId) {
      const validationError = validateTopLevelBoardName(trimmed, board.boardId);
      if (validationError) {
        toast.error(validationError);
        return;
      }
    }

    setSubmitting(true);
    try {
      await renameBoard(board.boardId, trimmed);
      toast.success(`게시판 이름이 '${trimmed}'(으)로 변경되었습니다.`);
      cancelEdit();
      await loadBoards();
    } catch (err) {
      toast.error(err?.message || '게시판 이름 수정에 실패했습니다.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteParent = async (parent, childCount) => {
    if (submitting) return;

    const confirmed = window.confirm(
      `'${parent.boardName}' 팀 게시판과 하위 게시판(${childCount}개)을 삭제하시겠습니까?\n관련 게시글, 첨부파일 및 댓글이 모두 영구 삭제됩니다.`
    );
    if (!confirmed) return;

    setSubmitting(true);
    try {
      await deleteBoard(parent.boardId);
      toast.success(`'${parent.boardName}' 팀 게시판이 삭제되었습니다.`);
      if (editingBoardId === parent.boardId) cancelEdit();
      if (addingChildParentId === parent.boardId) cancelAddChild();
      await loadBoards();
    } catch (err) {
      toast.error(err?.message || '게시판 삭제에 실패했습니다.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteChild = async (parent, child) => {
    if (submitting) return;

    const confirmed = window.confirm(
      `'${parent.boardName} > ${child.boardName}' 하위 게시판을 삭제하시겠습니까?\n관련 게시글, 첨부파일 및 댓글이 모두 영구 삭제됩니다.`
    );
    if (!confirmed) return;

    setSubmitting(true);
    try {
      await deleteBoard(child.boardId);
      toast.success(`'${child.boardName}' 하위 게시판이 삭제되었습니다.`);
      if (editingBoardId === child.boardId) cancelEdit();
      await loadBoards();
    } catch (err) {
      toast.error(err?.message || '하위 게시판 삭제에 실패했습니다.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleEditKeyDown = (e, board) => {
    if (e.nativeEvent?.isComposing) return;
    if (e.key === 'Enter') {
      e.preventDefault();
      handleRename(board);
    } else if (e.key === 'Escape') {
      e.preventDefault();
      cancelEdit();
    }
  };

  const handleAddChildKeyDown = (e, parentId) => {
    if (e.nativeEvent?.isComposing) return;
    if (e.key === 'Enter') {
      e.preventDefault();
      handleCreateChild(parentId);
    } else if (e.key === 'Escape') {
      e.preventDefault();
      cancelAddChild();
    }
  };

  return (
    <div className={styles.container}>
      <section className={styles.headerCard}>
        <div className={styles.headerTop}>
          <div>
            <h2 className={styles.heading}>
              팀별 게시판 현황 ({sortedParents.length}개)
            </h2>
            <p className={styles.subtitle}>
              팀 게시판과 하위 게시판을 생성, 이름 수정, 삭제할 수 있습니다.
            </p>
          </div>

          <button
            type="button"
            className={styles.secondaryButton}
            onClick={() => loadBoards()}
            disabled={loading || submitting}
          >
            <RefreshCw size={14} className={loading ? styles.spin : ''} />
            새로고침
          </button>
        </div>

        <form className={styles.createForm} onSubmit={handleCreateParent}>
          <input
            type="text"
            value={newParentName}
            onChange={(e) => setNewParentName(e.target.value)}
            maxLength={50}
            placeholder="새 팀 게시판 이름 입력 (예: 퀀트팀, 자산운용)"
            aria-label="새 팀 게시판 이름"
            className={styles.input}
            disabled={submitting}
          />
          <button
            type="submit"
            className={styles.primaryButton}
            disabled={submitting}
          >
            <Plus size={15} />
            팀 게시판 추가
          </button>
        </form>
      </section>

      {loading && sortedParents.length === 0 ? (
        <div className={styles.stateBox}>게시판 목록을 불러오는 중...</div>
      ) : loadError && sortedParents.length === 0 ? (
        <div className={styles.errorStateBox} role="alert">
          <p className={styles.errorText}>{loadError}</p>
          <button
            type="button"
            className={styles.secondaryButton}
            onClick={() => loadBoards()}
            disabled={loading || submitting}
          >
            <RefreshCw size={14} className={loading ? styles.spin : ''} />
            다시 시도
          </button>
        </div>
      ) : sortedParents.length === 0 ? (
        <div className={styles.stateBox}>등록된 팀 게시판이 없습니다.</div>
      ) : (
        <div className={styles.boardList}>
          {loadError && (
            <div className={styles.errorBanner} role="alert">
              <span className={styles.errorText}>{loadError}</span>
              <button
                type="button"
                className={styles.secondarySmallButton}
                onClick={() => loadBoards()}
                disabled={loading || submitting}
              >
                <RefreshCw size={13} className={loading ? styles.spin : ''} />
                다시 시도
              </button>
            </div>
          )}
          {sortedParents.map((parent) => {
            const isProtected = isAllBoardName(parent.boardName);
            const children = childrenByParentId.get(parent.boardId) || [];
            const isEditingParent = editingBoardId === parent.boardId;
            const isAddingChild = addingChildParentId === parent.boardId;

            return (
              <article key={parent.boardId} className={styles.boardCard}>
                <div className={styles.parentRow}>
                  <div className={styles.parentInfo}>
                    <Folder size={18} className={styles.folderIcon} />
                    {isEditingParent ? (
                      <div className={styles.inlineEditRow}>
                        <input
                          type="text"
                          value={editingBoardName}
                          onChange={(e) => setEditingBoardName(e.target.value)}
                          onKeyDown={(e) => handleEditKeyDown(e, parent)}
                          maxLength={50}
                          aria-label="팀 게시판 이름 수정"
                          className={styles.inlineInput}
                          disabled={submitting}
                          autoFocus
                        />
                        <button
                          type="button"
                          className={styles.primarySmallButton}
                          onClick={() => handleRename(parent)}
                          disabled={submitting}
                        >
                          <Check size={14} />
                          저장
                        </button>
                        <button
                          type="button"
                          className={styles.secondarySmallButton}
                          onClick={cancelEdit}
                          disabled={submitting}
                        >
                          <X size={14} />
                          취소
                        </button>
                      </div>
                    ) : (
                      <div className={styles.titleMeta}>
                        <h3 className={styles.parentTitle}>
                          {parent.boardName}
                        </h3>
                        {isProtected ? (
                          <span className={styles.protectedBadge}>
                            <ShieldCheck size={12} />
                            보호됨
                          </span>
                        ) : (
                          <span className={styles.countBadge}>
                            하위 {children.length}개
                          </span>
                        )}
                      </div>
                    )}
                  </div>

                  {!isEditingParent && (
                    <div className={styles.actions}>
                      <button
                        type="button"
                        className={styles.secondarySmallButton}
                        onClick={() => startAddChild(parent.boardId)}
                        disabled={submitting}
                      >
                        <Plus size={14} />
                        하위 게시판
                      </button>

                      {isProtected ? (
                        <span className={styles.protectedHint}>
                          이름변경·삭제 불가
                        </span>
                      ) : (
                        <>
                          <button
                            type="button"
                            className={styles.secondarySmallButton}
                            onClick={() => startEdit(parent)}
                            disabled={submitting}
                          >
                            <Pencil size={13} />
                            이름 수정
                          </button>
                          <button
                            type="button"
                            className={styles.dangerSmallButton}
                            onClick={() =>
                              handleDeleteParent(parent, children.length)
                            }
                            disabled={submitting}
                          >
                            <Trash2 size={13} />
                            삭제
                          </button>
                        </>
                      )}
                    </div>
                  )}
                </div>

                {(children.length > 0 || isAddingChild) && (
                  <div className={styles.childSection}>
                    {children.map((child) => {
                      const isEditingChild = editingBoardId === child.boardId;

                      return (
                        <div key={child.boardId} className={styles.childRow}>
                          <div className={styles.childInfo}>
                            <CornerDownRight
                              size={15}
                              className={styles.childIcon}
                            />
                            {isEditingChild ? (
                              <div className={styles.inlineEditRow}>
                                <input
                                  type="text"
                                  value={editingBoardName}
                                  onChange={(e) =>
                                    setEditingBoardName(e.target.value)
                                  }
                                  onKeyDown={(e) => handleEditKeyDown(e, child)}
                                  maxLength={50}
                                  aria-label="하위 게시판 이름 수정"
                                  className={styles.inlineInput}
                                  disabled={submitting}
                                  autoFocus
                                />
                                <button
                                  type="button"
                                  className={styles.primarySmallButton}
                                  onClick={() => handleRename(child)}
                                  disabled={submitting}
                                >
                                  <Check size={14} />
                                  저장
                                </button>
                                <button
                                  type="button"
                                  className={styles.secondarySmallButton}
                                  onClick={cancelEdit}
                                  disabled={submitting}
                                >
                                  <X size={14} />
                                  취소
                                </button>
                              </div>
                            ) : (
                              <span className={styles.childTitle}>
                                {child.boardName}
                              </span>
                            )}
                          </div>

                          {!isEditingChild && (
                            <div className={styles.actions}>
                              <button
                                type="button"
                                className={styles.secondarySmallButton}
                                onClick={() => startEdit(child)}
                                disabled={submitting}
                              >
                                <Pencil size={13} />
                                이름 수정
                              </button>
                              <button
                                type="button"
                                className={styles.dangerSmallButton}
                                onClick={() => handleDeleteChild(parent, child)}
                                disabled={submitting}
                              >
                                <Trash2 size={13} />
                                삭제
                              </button>
                            </div>
                          )}
                        </div>
                      );
                    })}

                    {isAddingChild && (
                      <div className={styles.addChildRow}>
                        <div className={styles.childInfo}>
                          <CornerDownRight
                            size={15}
                            className={styles.childIcon}
                          />
                          <input
                            type="text"
                            value={newChildName}
                            onChange={(e) => setNewChildName(e.target.value)}
                            onKeyDown={(e) =>
                              handleAddChildKeyDown(e, parent.boardId)
                            }
                            maxLength={50}
                            placeholder="예: 주간 보고서, 스터디"
                            aria-label="새 하위 게시판 이름"
                            className={styles.inlineInput}
                            disabled={submitting}
                            autoFocus
                          />
                        </div>
                        <div className={styles.inlineButtons}>
                          <button
                            type="button"
                            className={styles.primarySmallButton}
                            onClick={() => handleCreateChild(parent.boardId)}
                            disabled={submitting}
                          >
                            <Plus size={14} />
                            추가
                          </button>
                          <button
                            type="button"
                            className={styles.secondarySmallButton}
                            onClick={cancelAddChild}
                            disabled={submitting}
                          >
                            <X size={14} />
                            취소
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                )}
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default AdminBoardManage;
