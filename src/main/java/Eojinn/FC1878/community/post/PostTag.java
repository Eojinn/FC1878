package Eojinn.FC1878.community.post;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 게시글의 팀 · 선수 태그 (이름은 태그한 때 기준) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_post_tag", columnNames = {"post_id", "type", "ref_id"}))
public class PostTag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id")
    private Post post;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(10)")
    private TagType type;

    @Column(name = "ref_id", nullable = false)
    private Long refId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int sortOrder;

    /** 글 태그 한 개 만들기 (팀 또는 선수, 이름은 저장 당시 이름) */
    static PostTag of(Post post, TagType type, Long refId, String name, int sortOrder) {
        PostTag t = new PostTag();
        t.post = post;
        t.type = type;
        t.refId = refId;
        t.name = name;
        t.sortOrder = sortOrder;
        return t;
    }
}
